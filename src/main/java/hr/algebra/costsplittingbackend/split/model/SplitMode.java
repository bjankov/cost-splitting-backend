package hr.algebra.costsplittingbackend.split.model;

import hr.algebra.costsplittingbackend.split.strategy.SplitStrategy;

/** Način podjele. Svaka vrijednost ima točno jednu {@link SplitStrategy} implementaciju. */
public enum SplitMode { EQUAL, RATIO, EXACT }
