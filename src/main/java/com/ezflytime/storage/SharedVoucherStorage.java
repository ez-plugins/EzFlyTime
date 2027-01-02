package com.ezflytime.storage;

/** Voucher storage shared by several servers, so one voucher can only be redeemed on one of them. */
public interface SharedVoucherStorage extends VoucherStorage {

    /**
     * Marks a voucher as used.
     *
     * @return false when it was already used, possibly on another server; true when this call
     *         marked it, or when the storage could not be reached
     */
    boolean claim(String voucherId);

    /** Makes a claimed voucher usable again. */
    void release(String voucherId);
}
