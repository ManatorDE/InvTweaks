package de.manator.invtweaks;

import java.util.Set;

import de.manator.invtweaks.sorting.ItemSorter;

/** The config in memory. It never changes, a new one replaces it. */
public record Settings(Set<ContainerType> autoSorted, ItemSorter sorter, boolean clickSort, int stashRadius) {
}
