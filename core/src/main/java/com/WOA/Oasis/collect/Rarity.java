package com.WOA.Oasis.collect;

/** 稀有度（4 档）。 */
public enum Rarity {
    COMMON("Common"),
    RARE("Rare"),
    EPIC("Epic"),
    LEGENDARY("Legendary");

    public final String label;

    Rarity(String label) {
        this.label = label;
    }
}
