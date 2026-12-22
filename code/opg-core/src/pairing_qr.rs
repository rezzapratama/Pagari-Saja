//! Payload QR pairing: `pagari://pair/1?host=…&port=…&code=…&purpose=…`.
//!
//! Murni: tanpa I/O dan tanpa state. Kontrak ada di
//! `specs/016-pairing-qr-multiparent/contracts/pairing-qr.md`.
//! Perangkat anak memindai QR. Perangkat orang tua menempel URI yang sama.

use std::net::IpAddr;

/// Panjang total URI maksimum, dalam byte.
pub const PAIR_URI_MAX: usize = 512;

const SCHEME: &str = "pagari://";
const AUTHORITY: &str = "pair";
const VERSION: &str = "1";

/// Tujuan tiket. Menentukan alur mana yang boleh memakai QR.
#[derive(Debug, Clone, Copy, PartialEq, Eq, uniffi::Enum)]
pub enum PairPurpose {
    /// Perangkat anak memindai QR dashboard.
    Child,
    /// Perangkat orang tua tambahan menerima undangan.
    Parent,
}

impl PairPurpose {
    fn as_str(self) -> &'static str {
        match self {
            Self::Child => "child",
            Self::Parent => "parent",
        }
    }

    fn parse(value: &str) -> Option<Self> {
        match value {
            "child" => Some(Self::Child),
            "parent" => Some(Self::Parent),
            _ => None,
        }
    }
}

/// Isi QR yang sudah divalidasi.
#[derive(Debug, Clone, PartialEq, Eq, uniffi::Record)]
pub struct PairUri {
    pub host: String,
    pub port: u16,
    pub code: String,
    pub purpose: PairPurpose,
}

#[derive(Debug, thiserror::Error, PartialEq, Eq, uniffi::Error)]
pub enum PairUriError {
    #[error("URI pairing terlalu panjang")]
    TooLong,
    #[error("skema URI bukan pagari://pair")]
    BadScheme,
    #[error("versi URI pairing tidak dikenal. Perbarui aplikasi")]
    BadVersion,
    #[error("parameter URI pairing rusak")]
    BadParam,
    #[error("parameter URI pairing tidak lengkap")]
    MissingParam,
    #[error("alamat dashboard tidak valid atau tidak lengkap")]
    BadHost,
    #[error("port harus 1 sampai 65535")]
    BadPort,
    #[error("kode harus 6 digit")]
    BadCode,
    #[error("tujuan QR tidak dikenal")]
    BadPurpose,
}

impl PairUri {
    /// Urai dan validasi satu URI. Tolak semua yang tidak sesuai kontrak.
    pub fn parse(input: &str) -> Result<Self, PairUriError> {
        if input.len() > PAIR_URI_MAX {
            return Err(PairUriError::TooLong);
        }
        let rest = input.strip_prefix(SCHEME).ok_or(PairUriError::BadScheme)?;
        let (authority, query) = rest.split_once('?').ok_or(PairUriError::MissingParam)?;
        if query.contains('#') {
            return Err(PairUriError::BadParam);
        }

        let mut parts = authority.split('/');
        match (parts.next(), parts.next(), parts.next()) {
            (Some(AUTHORITY), Some(VERSION), None) => {}
            (Some(AUTHORITY), Some(_), None) => return Err(PairUriError::BadVersion),
            _ => return Err(PairUriError::BadScheme),
        }

        let mut host: Option<String> = None;
        let mut port: Option<u16> = None;
        let mut code: Option<String> = None;
        let mut purpose: Option<PairPurpose> = None;

        for pair in query.split('&') {
            let (name, value) = pair.split_once('=').ok_or(PairUriError::BadParam)?;
            if name.is_empty() || value.is_empty() {
                return Err(PairUriError::BadParam);
            }
            match name {
                "host" => set_once(&mut host, parse_host(value)?)?,
                "port" => set_once(&mut port, parse_port(value)?)?,
                "code" => set_once(&mut code, parse_code(value)?)?,
                "purpose" => set_once(
                    &mut purpose,
                    PairPurpose::parse(value).ok_or(PairUriError::BadPurpose)?,
                )?,
                _ => return Err(PairUriError::BadParam),
            }
        }

        Ok(Self {
            host: host.ok_or(PairUriError::MissingParam)?,
            port: port.ok_or(PairUriError::MissingParam)?,
            code: code.ok_or(PairUriError::MissingParam)?,
            purpose: purpose.ok_or(PairUriError::MissingParam)?,
        })
    }

    /// Bentuk URI kanonik: urutan tetap, host persen-encoded.
    pub fn to_uri(&self) -> String {
        format!(
            "{SCHEME}{AUTHORITY}/{VERSION}?host={}&port={}&code={}&purpose={}",
            encode_host(&self.host),
            self.port,
            self.code,
            self.purpose.as_str()
        )
    }
}

fn set_once<T>(slot: &mut Option<T>, value: T) -> Result<(), PairUriError> {
    if slot.is_some() {
        return Err(PairUriError::BadParam);
    }
    *slot = Some(value);
    Ok(())
}

fn parse_host(value: &str) -> Result<String, PairUriError> {
    let bytes = percent_decode(value).ok_or(PairUriError::BadHost)?;
    let host = String::from_utf8(bytes).map_err(|_| PairUriError::BadHost)?;
    if !valid_host(&host) {
        return Err(PairUriError::BadHost);
    }
    Ok(host)
}

fn parse_port(value: &str) -> Result<u16, PairUriError> {
    if value.is_empty() || value.len() > 5 || !value.bytes().all(|b| b.is_ascii_digit()) {
        return Err(PairUriError::BadPort);
    }
    match value.parse::<u32>() {
        Ok(n) if (1..=65535).contains(&n) => Ok(n as u16),
        _ => Err(PairUriError::BadPort),
    }
}

fn parse_code(value: &str) -> Result<String, PairUriError> {
    if value.len() == 6 && value.bytes().all(|b| b.is_ascii_digit()) {
        Ok(value.to_string())
    } else {
        Err(PairUriError::BadCode)
    }
}

/// Host boleh IPv4, IPv6, atau nama host. Zone id IPv6 belum didukung.
pub(crate) fn valid_host(host: &str) -> bool {
    if host.is_empty() || host.len() > 253 || host.contains('%') {
        return false;
    }
    if let Ok(ip) = host.parse::<IpAddr>() {
        // IPv6 link-local tanpa zone id tidak bisa dirutekan.
        return match ip {
            IpAddr::V4(_) => true,
            IpAddr::V6(v6) => (v6.segments()[0] & 0xffc0) != 0xfe80,
        };
    }
    host.split('.').all(|label| {
        !label.is_empty()
            && label.len() <= 63
            && !label.starts_with('-')
            && !label.ends_with('-')
            && label
                .bytes()
                .all(|b| b.is_ascii_alphanumeric() || b == b'-')
    })
}

fn percent_decode(value: &str) -> Option<Vec<u8>> {
    let bytes = value.as_bytes();
    let mut out = Vec::with_capacity(bytes.len());
    let mut i = 0;
    while i < bytes.len() {
        match bytes[i] {
            b'%' => {
                let hi = hex(bytes.get(i + 1).copied()?)?;
                let lo = hex(bytes.get(i + 2).copied()?)?;
                out.push(hi << 4 | lo);
                i += 3;
            }
            b => {
                out.push(b);
                i += 1;
            }
        }
    }
    Some(out)
}

fn hex(b: u8) -> Option<u8> {
    match b {
        b'0'..=b'9' => Some(b - b'0'),
        b'a'..=b'f' => Some(b - b'a' + 10),
        b'A'..=b'F' => Some(b - b'A' + 10),
        _ => None,
    }
}

fn encode_host(host: &str) -> String {
    let mut out = String::with_capacity(host.len());
    for b in host.bytes() {
        if b.is_ascii_alphanumeric() || matches!(b, b'-' | b'.' | b'_' | b'~') {
            out.push(b as char);
        } else {
            out.push_str(&format!("%{b:02X}"));
        }
    }
    out
}

/// Urai URI QR dari Kotlin atau Swift. Logika tetap di sini, bukan di platform.
#[uniffi::export]
pub fn parse_pair_uri(uri: String) -> Result<PairUri, PairUriError> {
    PairUri::parse(&uri)
}

#[cfg(test)]
mod tests {
    use super::*;

    fn sample() -> PairUri {
        PairUri {
            host: "192.168.1.10".into(),
            port: 8787,
            code: "042317".into(),
            purpose: PairPurpose::Child,
        }
    }

    #[test]
    fn terima_uri_valid() {
        assert_eq!(
            PairUri::parse("pagari://pair/1?host=192.168.1.10&port=8787&code=042317&purpose=child"),
            Ok(sample())
        );
        assert_eq!(
            PairUri::parse(
                "pagari://pair/1?host=2001%3Adb8%3A%3A1&port=8787&code=042317&purpose=child"
            )
            .unwrap()
            .host,
            "2001:db8::1"
        );
        assert_eq!(
            PairUri::parse(
                "pagari://pair/1?host=orangtua.local&port=443&code=999999&purpose=parent"
            ),
            Ok(PairUri {
                host: "orangtua.local".into(),
                port: 443,
                code: "999999".into(),
                purpose: PairPurpose::Parent,
            })
        );
    }

    #[test]
    fn urutan_parameter_bebas() {
        let a =
            PairUri::parse("pagari://pair/1?host=192.168.1.10&port=8787&code=042317&purpose=child");
        let b =
            PairUri::parse("pagari://pair/1?purpose=child&code=042317&port=8787&host=192.168.1.10");
        assert_eq!(a, b);
    }

    #[test]
    fn tolak_uri_tidak_valid() {
        let cases = [
            (
                "pagari://pair/2?host=1.2.3.4&port=8787&code=042317&purpose=child",
                PairUriError::BadVersion,
            ),
            (
                "pagari://pair/1?host=1.2.3.4&port=0&code=042317&purpose=child",
                PairUriError::BadPort,
            ),
            (
                "pagari://pair/1?host=1.2.3.4&port=65536&code=042317&purpose=child",
                PairUriError::BadPort,
            ),
            (
                "pagari://pair/1?host=1.2.3.4&port=8787&code=12345&purpose=child",
                PairUriError::BadCode,
            ),
            (
                "pagari://pair/1?host=1.2.3.4&port=8787&code=042317&purpose=owner",
                PairUriError::BadPurpose,
            ),
            (
                "pagari://pair/1?host=1.2.3.4&port=8787&code=042317",
                PairUriError::MissingParam,
            ),
            (
                "pagari://pair/1?host=1.2.3.4&port=8787&code=042317&purpose=child&x=1",
                PairUriError::BadParam,
            ),
            (
                "pagari://pair/1?host=1.2.3.4&host=5.6.7.8&port=8787&code=042317&purpose=child",
                PairUriError::BadParam,
            ),
            (
                "pagari://pair/1?host=1.2.3.4&port=8787&code=042317&purpose=child&purpose=parent",
                PairUriError::BadParam,
            ),
            (
                "pagari://pair/1?host=1.2.3.4%zz&port=8787&code=042317&purpose=child",
                PairUriError::BadHost,
            ),
            (
                "pagari://pair/1?host=fe80%3A%3A1&port=8787&code=042317&purpose=child",
                PairUriError::BadHost,
            ),
            (
                "pagari://pair/1?host=&port=8787&code=042317&purpose=child",
                PairUriError::BadParam,
            ),
            (
                "Alamat: 1.2.3.4:8787\nKode: 042317",
                PairUriError::BadScheme,
            ),
            (
                "pagari://pair/1?host=1.2.3.4&port=8787&code=042317&purpose=child#x",
                PairUriError::BadParam,
            ),
        ];
        for (input, want) in cases {
            assert_eq!(PairUri::parse(input), Err(want), "input = {input}");
        }
    }

    #[test]
    fn tolak_uri_terlalu_panjang() {
        let long = format!(
            "pagari://pair/1?host={}&port=8787&code=042317&purpose=child",
            "a".repeat(PAIR_URI_MAX)
        );
        assert_eq!(PairUri::parse(&long), Err(PairUriError::TooLong));
    }

    #[test]
    fn bolak_balik_kanonik() {
        for uri in [
            sample(),
            PairUri {
                host: "2001:db8::1".into(),
                port: 443,
                code: "000000".into(),
                purpose: PairPurpose::Parent,
            },
        ] {
            assert_eq!(PairUri::parse(&uri.to_uri()), Ok(uri));
        }
    }
}
