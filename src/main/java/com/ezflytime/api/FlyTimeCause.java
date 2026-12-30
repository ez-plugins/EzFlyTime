package com.ezflytime.api;

/** Why a player's flight time is changing. */
public enum FlyTimeCause {
    /** A redeemed voucher. */
    VOUCHER,
    /** {@code /flytime give|set|remove}. */
    ADMIN_COMMAND,
    /** A periodic auto-flight reward. */
    AUTO_REWARD,
    /** A call through {@link EzFlyTimeAPI}. */
    API,
    /** Anything else. */
    OTHER
}
