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

    // Security set 1 acceptance criteria for the offline public-source build:
    // 2-4: Package with R8 and sign the APK. No runtime decryption/loader, dummy code
    // or custom VM: none can conceal this repository, and a loader adds an entry point.
    // 7: Run only packaged code. The updater validates package identity and signer
    // before handing an APK to Android's installer; it never loads update code in-process.
    // 8: Keep sensitive input short-lived: clear unfinished PINs when sign-in pauses,
    // keep the PIN screen secure, and disable release debugging. Screen capture
    // protection is not memory protection. Android isolation does not guarantee
    // prevention of injection or memory dumps on a compromised operating system.
}
