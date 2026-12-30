package app.rimthan.farm;

/** Future service boundary. No credentials, network implementation or remote grants. */
interface OnlineAdminGateway {
    enum Result { UNAVAILABLE, DENIED, APPLIED }
    enum Audience { FARM_ACCOUNT, ALL_ELIGIBLE_ACCOUNTS, LINKED_LINE_ACCOUNT }
    final class Grant {
        final String requestId, accountReference;
        final Audience audience;
        final long satangPerAccount;
        Grant(String requestId, Audience audience, String accountReference, long satangPerAccount) {
            if(requestId==null||requestId.isEmpty()||audience==null||satangPerAccount<=0)
                throw new IllegalArgumentException("Invalid grant");
            if(audience!=Audience.ALL_ELIGIBLE_ACCOUNTS&&(accountReference==null||accountReference.isEmpty()))
                throw new IllegalArgumentException("Missing eligible account reference");
            this.requestId=requestId;this.audience=audience;
            this.accountReference=audience==Audience.ALL_ELIGIBLE_ACCOUNTS?null:accountReference;
            this.satangPerAccount=satangPerAccount;
        }
    }
    // A connected implementation must authorize the operator independently of the client,
    // resolve LINE only through a verified link, and deduplicate by requestId before applying.
    Result grant(Grant request);
    Result relayLockNotice(String incidentReference, long expiresAtMillis);
    OnlineAdminGateway OFFLINE = new OnlineAdminGateway() {
        @Override public Result grant(Grant request) { return Result.UNAVAILABLE; }
        @Override public Result relayLockNotice(String incidentReference,long expiresAtMillis) { return Result.UNAVAILABLE; }
    };
}
