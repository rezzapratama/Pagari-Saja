//! Key derivation and per-record sealing.

use chacha20poly1305::{
    aead::{Aead, Payload},
    KeyInit, XChaCha20Poly1305, XNonce,
};
use hkdf::Hkdf;
use rand::{rngs::OsRng, RngCore};
use sha2::Sha256;
use zeroize::Zeroizing;

use super::records::{RecordKind, StorageError};

pub const KEY_LEN: usize = 32;
pub const NONCE_LEN: usize = 24;
pub const MIN_SECRET_LEN: usize = 16;

/// HKDF-SHA256 of the pairing secret. The salt and info are fixed and versioned,
/// so the same secret always yields the same data key.
pub fn derive_data_key(pairing_secret: &[u8]) -> Result<Zeroizing<[u8; KEY_LEN]>, StorageError> {
    derive_data_key_with_salt(pairing_secret, b"opg-storage-salt-v1")
}

/// HKDF-SHA256 with a per-database salt. New databases store their salt in
/// `meta`; older ones keep the fixed salt so their records still open.
pub fn derive_data_key_with_salt(
    pairing_secret: &[u8],
    salt: &[u8],
) -> Result<Zeroizing<[u8; KEY_LEN]>, StorageError> {
    if pairing_secret.len() < MIN_SECRET_LEN {
        return Err(StorageError::KeyInvalid);
    }
    let hkdf = Hkdf::<Sha256>::new(Some(salt), pairing_secret);
    let mut key = Zeroizing::new([0u8; KEY_LEN]);
    hkdf.expand(b"opg-storage-key-v1", &mut key[..])
        .map_err(|_| StorageError::KeyInvalid)?;
    Ok(key)
}

/// What a ciphertext is bound to: moving it to another id, kind, device or time
/// must make decryption fail.
pub fn aad(kind: RecordKind, id: &str, device_id: &str, occurred_at_ms: u64) -> Vec<u8> {
    // Format lama, tanpa awalan panjang. Tetap dipakai untuk membuka record lama.
    let mut out = Vec::with_capacity(64 + id.len() + device_id.len());
    out.extend_from_slice(b"opg-storage-v1\0");
    out.extend_from_slice(kind.as_str().as_bytes());
    out.push(0);
    out.extend_from_slice(id.as_bytes());
    out.push(0);
    out.extend_from_slice(device_id.as_bytes());
    out.push(0);
    out.extend_from_slice(&occurred_at_ms.to_be_bytes());
    out
}

/// Format baru: setiap field diawali panjangnya, jadi NUL di id tidak bisa
/// membuat dua kombinasi field menghasilkan AAD yang sama.
fn aad_v2(kind: RecordKind, id: &str, device_id: &str, occurred_at_ms: u64) -> Vec<u8> {
    let kind = kind.as_str().as_bytes();
    let mut out = Vec::with_capacity(20 + kind.len() + id.len() + device_id.len());
    out.extend_from_slice(b"opg-storage-v2");
    for field in [kind, id.as_bytes(), device_id.as_bytes()] {
        out.extend_from_slice(&(field.len() as u32).to_be_bytes());
        out.extend_from_slice(field);
    }
    out.extend_from_slice(&occurred_at_ms.to_be_bytes());
    out
}

#[allow(clippy::too_many_arguments)]
pub fn seal(
    key: &[u8; KEY_LEN],
    kind: RecordKind,
    id: &str,
    device_id: &str,
    occurred_at_ms: u64,
    plaintext: &[u8],
) -> Result<(Vec<u8>, [u8; NONCE_LEN]), StorageError> {
    let cipher = XChaCha20Poly1305::new_from_slice(key).map_err(|_| StorageError::KeyInvalid)?;
    let mut nonce = [0u8; NONCE_LEN];
    OsRng.fill_bytes(&mut nonce);
    let aad = aad_v2(kind, id, device_id, occurred_at_ms);
    let ciphertext = cipher
        .encrypt(
            XNonce::from_slice(&nonce),
            Payload {
                msg: plaintext,
                aad: &aad,
            },
        )
        .map_err(|_| StorageError::KeyInvalid)?;
    Ok((ciphertext, nonce))
}

#[allow(clippy::too_many_arguments)]
pub fn open(
    key: &[u8; KEY_LEN],
    kind: RecordKind,
    id: &str,
    device_id: &str,
    occurred_at_ms: u64,
    nonce: &[u8],
    ciphertext: &[u8],
) -> Result<Vec<u8>, StorageError> {
    if nonce.len() != NONCE_LEN {
        return Err(StorageError::KeyInvalid);
    }
    let cipher = XChaCha20Poly1305::new_from_slice(key).map_err(|_| StorageError::KeyInvalid)?;
    // Record baru memakai AAD v2; record lama dibuka dengan format v1.
    for aad in [
        aad_v2(kind, id, device_id, occurred_at_ms),
        aad(kind, id, device_id, occurred_at_ms),
    ] {
        if let Ok(plain) = cipher.decrypt(
            XNonce::from_slice(nonce),
            Payload {
                msg: ciphertext,
                aad: &aad,
            },
        ) {
            return Ok(plain);
        }
    }
    Err(StorageError::KeyInvalid)
}

#[cfg(test)]
mod tests {
    use super::*;

    const SECRET: [u8; 32] = [9u8; 32];

    fn key() -> Zeroizing<[u8; KEY_LEN]> {
        derive_data_key(&SECRET).unwrap()
    }

    #[test]
    fn a_sealed_record_opens_with_the_same_fields() {
        let key = key();
        let (ciphertext, nonce) = seal(&key, RecordKind::Event, "a", "dev", 7, b"hello").unwrap();
        let plain = open(&key, RecordKind::Event, "a", "dev", 7, &nonce, &ciphertext).unwrap();
        assert_eq!(plain, b"hello");
    }

    #[test]
    fn a_short_secret_is_refused() {
        assert!(matches!(
            derive_data_key(&[1u8; MIN_SECRET_LEN - 1]),
            Err(StorageError::KeyInvalid)
        ));
        derive_data_key(&[1u8; MIN_SECRET_LEN]).unwrap();
    }

    #[test]
    fn the_wrong_key_fails() {
        let key = key();
        let (ciphertext, nonce) = seal(&key, RecordKind::Event, "a", "dev", 7, b"hello").unwrap();
        let other = derive_data_key(&[8u8; 32]).unwrap();
        assert!(matches!(
            open(
                &other,
                RecordKind::Event,
                "a",
                "dev",
                7,
                &nonce,
                &ciphertext
            ),
            Err(StorageError::KeyInvalid)
        ));
    }

    #[test]
    fn moving_a_ciphertext_to_other_fields_fails() {
        let key = key();
        let (ciphertext, nonce) = seal(&key, RecordKind::Event, "a", "dev", 7, b"hello").unwrap();
        let attempts = [
            open(&key, RecordKind::Domain, "a", "dev", 7, &nonce, &ciphertext),
            open(&key, RecordKind::Event, "b", "dev", 7, &nonce, &ciphertext),
            open(
                &key,
                RecordKind::Event,
                "a",
                "other",
                7,
                &nonce,
                &ciphertext,
            ),
            open(&key, RecordKind::Event, "a", "dev", 8, &nonce, &ciphertext),
        ];
        for attempt in attempts {
            assert!(matches!(attempt, Err(StorageError::KeyInvalid)));
        }
    }

    #[test]
    fn a_short_nonce_fails() {
        let key = key();
        let (ciphertext, _) = seal(&key, RecordKind::Event, "a", "dev", 7, b"hello").unwrap();
        assert!(matches!(
            open(
                &key,
                RecordKind::Event,
                "a",
                "dev",
                7,
                &[0u8; 12],
                &ciphertext
            ),
            Err(StorageError::KeyInvalid)
        ));
    }

    #[test]
    fn a_legacy_aad_record_still_opens() {
        let key = key();
        let nonce = [1u8; NONCE_LEN];
        let cipher = XChaCha20Poly1305::new_from_slice(&key[..]).unwrap();
        let legacy = aad(RecordKind::Event, "a", "dev", 7);
        let ciphertext = cipher
            .encrypt(
                XNonce::from_slice(&nonce),
                Payload {
                    msg: b"hello",
                    aad: &legacy,
                },
            )
            .unwrap();
        assert_eq!(
            open(&key, RecordKind::Event, "a", "dev", 7, &nonce, &ciphertext).unwrap(),
            b"hello"
        );
    }

    #[test]
    fn nul_bytes_in_ids_do_not_alias() {
        let key = key();
        let (ciphertext, nonce) = seal(&key, RecordKind::Event, "a", "b\0c", 7, b"hello").unwrap();
        assert!(matches!(
            open(&key, RecordKind::Event, "a\0b", "c", 7, &nonce, &ciphertext),
            Err(StorageError::KeyInvalid)
        ));
    }
}
