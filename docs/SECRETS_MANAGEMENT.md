# AURA V1.0 - Secrets Management Policy

## 1. Current State
For local development and Milestone 1-20 testing, AURA utilizes environment variables (e.g., via a `.env` file) or mock providers (e.g., `MOCK_USER_ID`, `AI_PROVIDER=mock`).

## 2. Production Requirements
Before deploying AURA V1.0 to production, the following secrets management policies MUST be enforced:

1. **No Hardcoded Secrets**: 
   - No API keys, database credentials, or tokens may be hardcoded in the repository.
   - Code reviews must enforce strict scanning (e.g., git-secrets or similar tools).

2. **Secret Storage**:
   - Use a dedicated secrets management service (e.g., AWS Secrets Manager, HashiCorp Vault, or Google Secret Manager).
   - The application must retrieve secrets at runtime or during initialization via secured IAM roles or service accounts.

3. **Android Keystore**:
   - The Android client MUST NOT store sensitive API keys (e.g., LLM keys).
   - Any client-side tokens (e.g., OAuth tokens, FCM tokens) must be stored securely using `EncryptedSharedPreferences` and the Android Keystore system.

4. **Database Credentials**:
   - Production database credentials must be rotated regularly.
   - Connections must enforce TLS encryption in transit.

5. **Access Control**:
   - Least privilege access must be enforced for all service accounts.
   - The AURA backend should only have access to the specific secrets required for its operational environment (Dev, Staging, Prod).
