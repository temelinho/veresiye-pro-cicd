package com.veresiyepro.model;

/**
 * Dükkânın ve sahibinin bilgileri (FR-17).
 *
 * @param phone 05XXXXXXXXX biçiminde; girilmemişse null
 * @param email girilmemişse null
 */
public record ShopProfile(String shopName, String ownerName, String phone, String email) {
}
