use clap::{Parser, Subcommand, ValueEnum};
use opg_core::policy::parse::parse_rules_json;
use opg_core::policy::profile::{ApplyOutcome, PolicyProfile, PolicyRequest};
use opg_core::{PairPurpose, PairUri, generate_keypair, generate_pairing_code};
use opg_net::discovery::{PROTO_VERSION, SERVICE_TYPE};
use std::path::PathBuf;

/// Antarmuka baris perintah (CLI) untuk Open Parental Guard (Pagari Saja)
#[derive(Parser)]
#[command(name = "opg-cli", version, about)]
struct Cli {
    #[command(subcommand)]
    command: Commands,
}

#[derive(Clone, Copy, ValueEnum)]
enum PurposeArg {
    Child,
    Parent,
}

impl From<PurposeArg> for PairPurpose {
    fn from(value: PurposeArg) -> Self {
        match value {
            PurposeArg::Child => PairPurpose::Child,
            PurposeArg::Parent => PairPurpose::Parent,
        }
    }
}

#[derive(Subcommand)]
enum Commands {
    /// Menampilkan informasi protokol dan konstanta jaringan OPG
    Info,
    /// Membuat kode pairing baru dari opg-core
    PairCode,
    /// Menghasilkan pasangan kunci baru dari opg-core
    Keygen,
    /// Mengurai URI tiket pairing dan menampilkan isinya
    PairUri {
        /// Contoh: pagari://pair/1?host=127.0.0.1&port=8787&code=042317&purpose=child
        uri: String,
    },
    /// Menampilkan URI tiket pairing untuk alamat tertentu
    Ticket {
        #[arg(long, default_value = "127.0.0.1")]
        host: String,
        #[arg(long, default_value_t = 8787)]
        port: u16,
        /// Kode 6 digit. Dibuat baru bila kosong.
        #[arg(long)]
        code: Option<String>,
        #[arg(long, value_enum, default_value_t = PurposeArg::Child)]
        purpose: PurposeArg,
    },
    /// Memeriksa berkas aturan kebijakan JSON
    PolicyCheck { file: PathBuf },
    /// Menerapkan aturan ke profil kosong dengan versi harapan
    PolicyApply {
        file: PathBuf,
        #[arg(long, default_value_t = 0)]
        expected: u64,
        #[arg(long, default_value = "diagnostic")]
        request_id: String,
    },
}

fn main() {
    let cli = Cli::parse();

    match cli.command {
        Commands::Info => {
            println!("Service mDNS : {}", SERVICE_TYPE);
            println!("Versi Proto  : {}", PROTO_VERSION);
        }
        Commands::PairCode => {
            let code = generate_pairing_code();
            println!("Kode Pairing : {}", code);
        }
        Commands::Keygen => {
            let kp = generate_keypair();
            println!("Public Key ({} bytes): {:?}", kp.public.len(), kp.public);
            println!("Secret Key ({} bytes): [tersembunyi]", kp.secret.len());
        }
        Commands::PairUri { uri } => match PairUri::parse(&uri) {
            Ok(parsed) => {
                println!("Host        : {}", parsed.host);
                println!("Port        : {}", parsed.port);
                println!("Kode        : {}", parsed.code);
                println!(
                    "Tujuan      : {}",
                    match parsed.purpose {
                        PairPurpose::Child => "child",
                        PairPurpose::Parent => "parent",
                    }
                );
                println!("URI kanonik : {}", parsed.to_uri());
            }
            Err(error) => {
                eprintln!("URI tidak valid: {error}");
                std::process::exit(1);
            }
        },
        Commands::Ticket {
            host,
            port,
            code,
            purpose,
        } => {
            let uri = PairUri {
                host,
                port,
                code: code.unwrap_or_else(generate_pairing_code),
                purpose: purpose.into(),
            };
            println!("{}", uri.to_uri());
        }
        Commands::PolicyCheck { file } => {
            let json = match std::fs::read_to_string(&file) {
                Ok(json) => json,
                Err(error) => {
                    eprintln!("Tidak dapat membaca {}: {error}", file.display());
                    std::process::exit(1);
                }
            };
            match parse_rules_json(&json) {
                Ok(rules) => println!(
                    "OK: {} aplikasi diblokir, {} domain diblokir, {} kata kunci",
                    rules.blocked_packages.len(),
                    rules.blocked_domains.len(),
                    rules.keywords.len()
                ),
                Err(error) => {
                    eprintln!("Aturan tidak valid: {error}");
                    std::process::exit(1);
                }
            }
        }
        Commands::PolicyApply {
            file,
            expected,
            request_id,
        } => {
            let json = match std::fs::read_to_string(&file) {
                Ok(json) => json,
                Err(error) => {
                    eprintln!("Tidak dapat membaca {}: {error}", file.display());
                    std::process::exit(1);
                }
            };
            let rules = match parse_rules_json(&json) {
                Ok(rules) => rules,
                Err(error) => {
                    eprintln!("Aturan tidak valid: {error}");
                    std::process::exit(1);
                }
            };
            let mut profile = PolicyProfile::new("diagnostic").expect("id tetap valid");
            let request = PolicyRequest {
                expected_version: expected,
                request_id,
                rules,
            };
            match profile.apply(&request) {
                Ok(ApplyOutcome::Applied { version }) => {
                    println!("Diterapkan. Versi baru: {version}")
                }
                Ok(ApplyOutcome::Replayed { version }) => {
                    println!("Replay. Versi tersimpan: {version}")
                }
                Err(error) => {
                    eprintln!("Ditolak: {error}");
                    std::process::exit(1);
                }
            }
        }
    }
}
