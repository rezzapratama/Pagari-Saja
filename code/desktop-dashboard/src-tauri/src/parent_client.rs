//! Klien pairing untuk dashboard orang tua kedua.
//!
//! Dashboard kedua menempel URI undangan, lalu memanggil `/pair` milik
//! dashboard pemilik dengan `purpose=parent`. Sertifikat dashboard pemilik
//! belum dikenal saat pairing pertama, jadi sertifikat itu diterima sekali
//! (TOFU) dan fingerprint-nya disimpan untuk panggilan berikutnya.

use std::io::{Read, Write};
use std::net::TcpStream;
use std::sync::{Arc, Mutex};
use std::time::Duration;

use rustls::client::danger::{HandshakeSignatureValid, ServerCertVerified, ServerCertVerifier};
use rustls::crypto::CryptoProvider;
use rustls::pki_types::{CertificateDer, ServerName, UnixTime};
use rustls::{ClientConfig, ClientConnection, DigitallySignedStruct, SignatureScheme, StreamOwned};

pub struct ParentPairResult {
    pub token: String,
    /// Fingerprint SHA-256 sertifikat dashboard pemilik.
    pub cert_pin: String,
    /// Peran yang diberikan undangan; None dari dashboard lama.
    pub role: Option<opg_core::roles::Role>,
}

struct PinVerifier {
    expected: Option<String>,
    seen: Mutex<Option<String>>,
    provider: Arc<CryptoProvider>,
}

impl std::fmt::Debug for PinVerifier {
    fn fmt(&self, f: &mut std::fmt::Formatter<'_>) -> std::fmt::Result {
        f.write_str("PinVerifier")
    }
}

impl ServerCertVerifier for PinVerifier {
    fn verify_server_cert(
        &self,
        end_entity: &CertificateDer<'_>,
        _intermediates: &[CertificateDer<'_>],
        _server_name: &ServerName<'_>,
        _ocsp_response: &[u8],
        _now: UnixTime,
    ) -> Result<ServerCertVerified, rustls::Error> {
        let pin = opg_core::sha256_hex(end_entity.as_ref());
        if self
            .expected
            .as_ref()
            .is_some_and(|expected| expected != &pin)
        {
            return Err(rustls::Error::General("certificate pin mismatch".into()));
        }
        *self.seen.lock().unwrap() = Some(pin);
        Ok(ServerCertVerified::assertion())
    }

    fn verify_tls12_signature(
        &self,
        message: &[u8],
        cert: &CertificateDer<'_>,
        dss: &DigitallySignedStruct,
    ) -> Result<HandshakeSignatureValid, rustls::Error> {
        rustls::crypto::verify_tls12_signature(
            message,
            cert,
            dss,
            &self.provider.signature_verification_algorithms,
        )
    }

    fn verify_tls13_signature(
        &self,
        message: &[u8],
        cert: &CertificateDer<'_>,
        dss: &DigitallySignedStruct,
    ) -> Result<HandshakeSignatureValid, rustls::Error> {
        rustls::crypto::verify_tls13_signature(
            message,
            cert,
            dss,
            &self.provider.signature_verification_algorithms,
        )
    }

    fn supported_verify_schemes(&self) -> Vec<SignatureScheme> {
        self.provider
            .signature_verification_algorithms
            .supported_schemes()
    }
}

/// Tukar kode undangan dengan dashboard pemilik.
/// [expected_pin] diisi setelah pairing pertama; `None` berarti TOFU.
pub fn connect(
    host: &str,
    port: u16,
    code: &str,
    device_name: &str,
    child_id: &str,
    parent_public_key: &str,
    expected_pin: Option<&str>,
) -> Result<ParentPairResult, String> {
    #[allow(deprecated)] // belum ada pengganti di rustls 0.23.49
    let provider = Arc::new(rustls::crypto::ring::default_provider());
    let verifier = Arc::new(PinVerifier {
        expected: expected_pin.map(str::to_string),
        seen: Mutex::new(None),
        provider: provider.clone(),
    });
    let config = ClientConfig::builder_with_provider(provider)
        .with_safe_default_protocol_versions()
        .map_err(|e| e.to_string())?
        .dangerous()
        .with_custom_certificate_verifier(verifier.clone())
        .with_no_client_auth();
    let server_name = ServerName::try_from(host.to_string()).map_err(|e| e.to_string())?;
    let connection =
        ClientConnection::new(Arc::new(config), server_name).map_err(|e| e.to_string())?;
    let tcp = TcpStream::connect((host, port)).map_err(|e| e.to_string())?;
    tcp.set_read_timeout(Some(Duration::from_secs(15)))
        .map_err(|e| e.to_string())?;
    tcp.set_write_timeout(Some(Duration::from_secs(15)))
        .map_err(|e| e.to_string())?;
    let mut stream = StreamOwned::new(connection, tcp);

    let body = serde_json::json!({
        "code": code,
        "device_name": device_name,
        "purpose": "parent",
        "child_id": child_id,
        "parent_public_key": parent_public_key,
    })
    .to_string();
    let request = format!(
        "POST /pair HTTP/1.1\r\nHost: {host}:{port}\r\nContent-Type: application/json\r\nContent-Length: {}\r\nConnection: close\r\n\r\n{body}",
        body.len()
    );
    stream
        .write_all(request.as_bytes())
        .map_err(|e| e.to_string())?;

    // Server menutup koneksi tanpa close_notify; data yang sudah masuk tetap dipakai.
    let mut response = Vec::new();
    let _ = stream.read_to_end(&mut response);
    let response = String::from_utf8_lossy(&response);
    let body = response
        .split_once("\r\n\r\n")
        .map(|(_, body)| body)
        .unwrap_or("");
    let json: serde_json::Value =
        serde_json::from_str(body).map_err(|_| "Dashboard tidak menjawab JSON.".to_string())?;
    if json.get("status").and_then(|s| s.as_str()) != Some("paired") {
        return Err(format!(
            "Pairing ditolak: {}",
            json.get("status")
                .and_then(|s| s.as_str())
                .unwrap_or("tanpa status")
        ));
    }
    let token = json
        .get("token")
        .and_then(|t| t.as_str())
        .ok_or("Token tidak ada di jawaban.")?
        .to_string();
    let cert_pin = verifier
        .seen
        .lock()
        .unwrap()
        .clone()
        .ok_or("Sertifikat dashboard tidak terbaca.")?;
    let role = json
        .get("role")
        .and_then(|r| r.as_str())
        .and_then(opg_core::roles::Role::parse);
    Ok(ParentPairResult {
        token,
        cert_pin,
        role,
    })
}

#[cfg(test)]
mod tests {
    use super::*;

    /// Butuh server pairing hidup di 127.0.0.1:48219 dengan kode 000000
    /// dan satu undangan orang tua aktif.
    #[test]
    #[ignore = "butuh dashboard pemilik hidup"]
    fn pairing_ke_dashboard_hidup() {
        let public = "ab".repeat(32);
        let identity = opg_core::child_id_from_token(&public);
        let result = connect(
            "127.0.0.1",
            48219,
            "000000",
            "dashboard-2",
            &identity,
            &public,
            None,
        )
        .unwrap();
        assert!(!result.token.is_empty());
        assert_eq!(result.cert_pin.len(), 64);
    }
}
