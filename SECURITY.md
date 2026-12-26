# Security Policy

## Supported Versions

| Version | Supported |
| ------- | --------- |
| `1.x`   | ✅ Yes     |

## Reporting a Vulnerability

If you discover a security vulnerability in **GSM**, please **do not** open a public GitHub issue.

Instead, report it privately via GitHub Security Advisories or contact the maintainer directly through the [JvarasDev profile](https://github.com/JvarasDev).

Please include:
- A clear description of the vulnerability and potential impact.
- Reproduction steps or a minimal proof of concept.
- Affected files, endpoints, or configuration.

You can expect an initial acknowledgement within **72 hours**.

## Security Architecture Summary

- **Local persistence at rest:** Room database encrypted with **SQLCipher**; passphrase wrapped via Android Keystore (`SecurityKeyManager`).
- **Field-level encryption:** Sensitive ticket/chat payloads encrypted with **AES-256-GCM** (`GsmCryptoManager`) before Firestore persistence. *(Note: the public showcase uses a static demo key; production deployments must provision per-organization keys via server/Keystore.)*
- **Access control (RBAC):** 4-role polymorphic policy hierarchy (`PoliticaRol`: `CLIENTE`, `ADMINISTRADOR`, `TECNICO`, `SUPERVISOR`) enforced in repositories, ViewModels, UI, and `firestore.rules`.
- **Secrets management:** All API keys, Flow credentials, Appwrite IDs, `google-services.json`, and release keystores are excluded from version control and injected through `local.properties` / Cloud Functions environment variables.
