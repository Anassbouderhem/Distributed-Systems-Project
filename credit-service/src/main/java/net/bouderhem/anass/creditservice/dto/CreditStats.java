package net.bouderhem.anass.creditservice.dto;

public record CreditStats(long pending, long accepted, long refused, Double averageDecisionSeconds) {
}
