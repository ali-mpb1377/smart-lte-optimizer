package com.smartlte.optimizer.domain.analyzer

object CellKey {
    /** Stable identity of a cell: ECI if known, otherwise PCI. null if neither is known. */
    fun of(eci: Int?, pci: Int?): String? = eci?.toString() ?: pci?.let { "p$it" }
}
