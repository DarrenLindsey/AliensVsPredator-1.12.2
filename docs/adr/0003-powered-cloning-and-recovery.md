# 0003: Keep clone equipment with its body

**Status:** Superseded by [0010](0010-built-in-sync-replaces-cloning.md) (2026-12-02): the Clone Vat and Shell Storage Pod were removed.  
**Recorded:** 2026-11-30, from local commits dated November 26–28

## Context and decision

The port's cloning roadmap calls for each body to keep its own inventory.
Grow shells in a vacant pod next to a powered Clone Vat. Ordinary growth uses
biomass and 600 powered ticks at 20 FE/t; identified Xenomorph DNA can grow a
shell with a chitin armor bonus. The chitin bonus follows that body.

A live body switch stores the current body's inventory in the vacant source
pod and loads the destination body's inventory. Optional death recovery
(enabled by default) runs after vanilla respawn. It searches for the nearest
viable owned shell in the death dimension, loads shell gear first, and then
merges items the respawned player already retained without replacing shell
gear. It does not retrieve vanilla drops from the death location. The normal
spawn remains the fallback when no shell is eligible.

## Trade-offs and evidence

Keeping distinct loadouts makes a shell a meaningful choice, but requires
explicit tests for item conservation, blocked exits, and both keepInventory
settings. Loading cold candidates can stall the server if the search grows;
profile before changing nearest-shell behavior.

Source: 9d75b0a6, dca4427e, fefc6333, e6f7b0cd, 28e4abd4. The placement test
passed. The `poweredGrowthAndIndependentLiveLoadouts` GameTest now verifies
that growth stalls without power, completes with 12,000 FE, and that a
blocked transfer leaves both pods and the player unchanged. A server-only
test player round-trips two distinct named loadouts and exact slot/count
data. The two `CloneRecoverySmoke` GameTests call vanilla's player-copy step
with keepInventory on and off, then check the mod's recovery routine. They
verify the nearest safe exit, skipping a blocked closer pod, and an unchanged
normal respawn when neither pod is usable. With keepInventory off, only the
shell gear and XP return. With it on, retained offhand gear and XP are merged,
existing shell gear is preserved, and exactly three excess ingots drop at
the exit. The DNA-grown shell grants +2 armor on transfer and death recovery;
the bonus does not carry into an ordinary body.

Evidence: 14 required tests passed, the log SHA-256 matched, and the mod JAR
contained no fixtures. See
`build/avp-smoke/9c8f546c-fc47-4239-ba0f-906638b1c627/evidence.json`.
The fixtures substitute same-level server positioning for the teleport
handshake. Connected Survival death, the queued respawn callback, vanilla
drops at the death site, cross-dimension recovery and client sync still
need separate verification.
