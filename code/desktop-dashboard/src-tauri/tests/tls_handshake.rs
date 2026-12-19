//! Real TLS handshakes against the vendored `tiny_http` server.

use std::io::{Read, Write};
use std::net::{SocketAddr, TcpStream};
use std::sync::Arc;
use std::time::Duration;

use rustls::pki_types::{CertificateDer, ServerName};
use rustls::{ClientConfig, ClientConnection, RootCertStore, StreamOwned};
use tiny_http::{Response, Server, SslConfig};

struct TestPki {
    cert_der: CertificateDer<'static>,
    cert_pem: Vec<u8>,
    key_pem: Vec<u8>,
}

fn test_pki() -> TestPki {
    let rcgen::CertifiedKey { cert, signing_key } =
        rcgen::generate_simple_self_signed(vec!["localhost".to_string()]).unwrap();
    TestPki {
        cert_der: cert.der().clone(),
        cert_pem: cert.pem().into_bytes(),
        key_pem: signing_key.serialize_pem().into_bytes(),
    }
}

fn start_server(pki: &TestPki) -> SocketAddr {
    start_server_at(("127.0.0.1", 0), pki)
}

fn start_server_at(bind: (&str, u16), pki: &TestPki) -> SocketAddr {
    let ssl = SslConfig {
        certificate: pki.cert_pem.clone(),
        private_key: pki.key_pem.clone(),
    };
    let server = Server::https(bind, ssl).expect("https server");
    let addr = server.server_addr().to_ip().expect("ip addr");
    std::thread::spawn(move || {
        for mut request in server.incoming_requests() {
            {
                let mut body = Vec::new();
                let _ = request.as_reader().read_to_end(&mut body);
            }
            let _ = request.respond(Response::from_string("ok"));
        }
    });
    addr
}

#[allow(deprecated)] // ring has no post-quantum key exchange; the tests only need TLS.
fn client_config(trusted: &CertificateDer<'static>) -> ClientConfig {
    let mut roots = RootCertStore::empty();
    roots.add(trusted.clone()).unwrap();
    ClientConfig::builder_with_provider(Arc::new(rustls::crypto::ring::default_provider()))
        .with_safe_default_protocol_versions()
        .unwrap()
        .with_root_certificates(roots)
        .with_no_client_auth()
}

fn connect(addr: SocketAddr, config: ClientConfig) -> StreamOwned<ClientConnection, TcpStream> {
    let name = ServerName::try_from("localhost").unwrap();
    let conn = ClientConnection::new(Arc::new(config), name).unwrap();
    let sock = TcpStream::connect_timeout(&addr, Duration::from_secs(5)).unwrap();
    sock.set_read_timeout(Some(Duration::from_secs(5))).unwrap();
    sock.set_write_timeout(Some(Duration::from_secs(5)))
        .unwrap();
    StreamOwned::new(conn, sock)
}

fn get(stream: &mut StreamOwned<ClientConnection, TcpStream>) -> String {
    stream
        .write_all(b"GET /ping HTTP/1.1\r\nHost: localhost\r\nConnection: close\r\n\r\n")
        .expect("request write");
    let mut response = Vec::new();
    // The vendored server closes the TCP stream without a TLS close_notify, so
    // rustls reports an error after the response bytes have been read.
    let _ = stream.read_to_end(&mut response);
    String::from_utf8_lossy(&response).into_owned()
}

#[test]
fn tls_handshake_succeeds_ten_times_with_the_server_certificate() {
    let pki = test_pki();
    let addr = start_server(&pki);
    for attempt in 0..10 {
        let mut stream = connect(addr, client_config(&pki.cert_der));
        let response = get(&mut stream);
        assert!(
            response.starts_with("HTTP/1.1 200"),
            "attempt {attempt}: {response}"
        );
    }
}

fn raw_tls_request(addr: SocketAddr, trusted: &CertificateDer<'static>, payload: &[u8]) -> Vec<u8> {
    let mut stream = connect(addr, client_config(trusted));
    let _ = stream.write_all(payload);
    let mut response = Vec::new();
    let _ = stream.read_to_end(&mut response);
    response
}

#[test]
fn tls_serves_the_same_certificate_on_every_connection() {
    let pki = test_pki();
    let addr = start_server(&pki);
    for attempt in 0..3 {
        let mut stream = connect(addr, client_config(&pki.cert_der));
        stream
            .write_all(b"GET /ping HTTP/1.1\r\nHost: localhost\r\nConnection: close\r\n\r\n")
            .unwrap();
        let mut byte = [0u8; 1];
        let _ = stream.read(&mut byte);
        let peer = stream.conn.peer_certificates().expect("peer certificates");
        assert_eq!(peer[0], pki.cert_der, "attempt {attempt}");
    }
}

#[test]
fn tls_rejects_a_client_that_trusts_another_ca_ten_times() {
    let pki = test_pki();
    let other = test_pki();
    let addr = start_server(&pki);
    for attempt in 0..10 {
        let mut stream = connect(addr, client_config(&other.cert_der));
        let written = stream.write_all(b"GET /ping HTTP/1.1\r\nHost: localhost\r\n\r\n");
        let mut response = Vec::new();
        let read = stream.read_to_end(&mut response);
        assert!(
            written.is_err() || read.is_err(),
            "attempt {attempt} was accepted"
        );
        assert!(
            response.is_empty(),
            "attempt {attempt}: {}",
            String::from_utf8_lossy(&response)
        );
    }
}

#[test]
fn tls_refuses_a_key_that_does_not_match_the_certificate() {
    let pki = test_pki();
    let other = test_pki();
    let ssl = SslConfig {
        certificate: pki.cert_pem,
        private_key: other.key_pem,
    };
    let result = Server::https(("127.0.0.1", 0), ssl);
    assert!(result.is_err(), "mismatched key was accepted");
}

#[test]
fn tls_invalid_key_error_does_not_leak_key_material() {
    const MARKER: &str = "SENSITIVE-MARKER-NOT-A-KEY";
    let ssl = SslConfig {
        certificate: test_pki().cert_pem,
        private_key: format!("-----BEGIN PRIVATE KEY-----\n{MARKER}\n-----END PRIVATE KEY-----\n")
            .into_bytes(),
    };
    let error = match Server::https(("127.0.0.1", 0), ssl) {
        Ok(_) => panic!("server started with an invalid key"),
        Err(error) => error.to_string(),
    };
    assert!(!error.contains(MARKER), "key material leaked: {error}");
}

fn lan_ip() -> Option<std::net::IpAddr> {
    let sock = std::net::UdpSocket::bind("0.0.0.0:0").ok()?;
    sock.connect("8.8.8.8:80").ok()?;
    match sock.local_addr().ok()? {
        SocketAddr::V4(addr) if !addr.ip().is_loopback() => Some(std::net::IpAddr::V4(*addr.ip())),
        _ => None,
    }
}

#[test]
fn tls_listens_on_all_interfaces_and_keeps_its_port() {
    let pki = test_pki();
    let addr = start_server_at(("0.0.0.0", 0), &pki);
    assert!(addr.ip().is_unspecified(), "bound to {}", addr.ip());
    let port = addr.port();

    let loopback = SocketAddr::from(([127, 0, 0, 1], port));
    let mut stream = connect(loopback, client_config(&pki.cert_der));
    assert!(get(&mut stream).starts_with("HTTP/1.1 200"));

    if let Some(ip) = lan_ip() {
        let lan = SocketAddr::new(ip, port);
        let mut stream = connect(lan, client_config(&pki.cert_der));
        assert!(
            get(&mut stream).starts_with("HTTP/1.1 200"),
            "LAN address {lan} was not served"
        );
    }
}

#[test]
fn tls_limits_forged_content_length() {
    let pki = test_pki();
    let addr = start_server(&pki);
    let response = raw_tls_request(
        addr,
        &pki.cert_der,
        b"POST /pair HTTP/1.1\r\nHost: localhost\r\nContent-Length: 999999999999\r\n\r\nabc",
    );
    let text = String::from_utf8_lossy(&response);
    assert!(
        text.is_empty() || text.contains("413") || text.contains("400"),
        "{text}"
    );

    let mut stream = connect(addr, client_config(&pki.cert_der));
    assert!(get(&mut stream).starts_with("HTTP/1.1 200"));
}

#[test]
fn tls_limits_header_count() {
    let pki = test_pki();
    let addr = start_server(&pki);
    let mut payload = b"GET /ping HTTP/1.1\r\nHost: localhost\r\n".to_vec();
    for index in 0..150 {
        payload.extend_from_slice(format!("X-Test-{index}: value\r\n").as_bytes());
    }
    payload.extend_from_slice(b"\r\n");
    let response = raw_tls_request(addr, &pki.cert_der, &payload);
    let text = String::from_utf8_lossy(&response);
    assert!(
        !text.contains("HTTP/1.1 200"),
        "header flood served: {text}"
    );

    let mut stream = connect(addr, client_config(&pki.cert_der));
    assert!(get(&mut stream).starts_with("HTTP/1.1 200"));
}

#[test]
fn tls_limits_idle_timeout() {
    let pki = test_pki();
    let addr = start_server(&pki);
    let mut sock = TcpStream::connect_timeout(&addr, Duration::from_secs(5)).unwrap();
    sock.set_read_timeout(Some(Duration::from_secs(15)))
        .unwrap();
    let start = std::time::Instant::now();
    let mut buffer = [0u8; 64];
    let read = sock.read(&mut buffer);
    assert!(
        start.elapsed() < Duration::from_secs(15),
        "idle read blocked"
    );
    assert!(
        matches!(read, Ok(0)) || read.is_err(),
        "idle connection returned {read:?}"
    );

    let mut stream = connect(addr, client_config(&pki.cert_der));
    assert!(get(&mut stream).starts_with("HTTP/1.1 200"));
}
