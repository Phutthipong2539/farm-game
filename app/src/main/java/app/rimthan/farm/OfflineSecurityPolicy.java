package app.rimthan.farm;

/** Offline boundaries. No network transport, signing key, or admin bypass is bundled. */
final class OfflineSecurityPolicy {
    private OfflineSecurityPolicy() {}

    enum UnlockDecision { APPROVED, DENIED, AUTHORITY_UNAVAILABLE }

    /** An independent administrator must authenticate the exact pending lock event. */
    interface UnlockAuthority {
        UnlockDecision authorize(String installationId, String lockEventId, byte[] proof);
    }

    static final UnlockAuthority NO_ADMIN = (installationId, lockEventId, proof) ->
            UnlockDecision.AUTHORITY_UNAVAILABLE;

    // An eventual integration must bind approval to a single lock event, reject stale
    // or reused proofs, and atomically consume the approval with the lock update.
    // Never log the PIN, the proof, or a private key. Normal timed expiry remains separate.

    interface OperationsPlan {
        // Encrypt and verify recovery offline before using any independent backup service.
        void planIndependentBackup(String encryptedBackupReference);
        void planPatchReview(long dueAtMillis);
        void planExternalAudit(long dueAtMillis);
    }

    // Use packaged code and platform signing. Do not add a runtime executable loader
    // merely to hide code. Dummy code and a custom interpreter are not trust boundaries.
    // App sandboxing is not a guarantee against injection or dumps on a compromised OS.
}
