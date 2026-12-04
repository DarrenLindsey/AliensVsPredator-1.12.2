# iChunUtil (bundled)

This folder is **iChunUtil by iChun**, a shared library for iChun's mods, copied from
https://github.com/iChun/iChunUtil (branch `1.21`, commit `e809b85`, iChunUtil 1.0.3 for Minecraft 1.21–1.21.1).

It is licensed under the **GNU Lesser General Public License v3.0** (`COPYING.LESSER`, with the GPL v3 text it
builds on in `COPYING`). It is built as its own mod jar (`modId = ichunutil`) and shipped inside the
AliensVsPredator jar as a jar-in-jar, so it stays a separate, replaceable library: if a player installs a newer
iChunUtil themselves, NeoForge uses that one instead.

AliensVsPredator uses it for the Sync-based cloning port (`org.avp.sync`).

Changes made here (all permitted by the LGPL; the original copyright notices are kept):
- Only the `common` and `neoforge` source sets, merged into one NeoForge project (`build.gradle`).
- Fabric `@Environment(EnvType.CLIENT)` annotations replaced by NeoForge `@OnlyIn(Dist.CLIENT)` in the source
  (upstream swaps them at build time).
- `neoforge.mods.toml` and `pack.mcmeta` filled in with fixed values instead of build-time placeholders.
- `refmap` removed from `ichunutil.mixins.json` (NeoForge runs on Mojang names, so no refmap is needed).
- `themes.zip` pre-built from upstream's `themes/` folder; the unused `heads/` data is left out.
- toml4j (MIT) is shipped as a library jar beside it rather than shaded.

To update: copy the newer branch's `common/src/main` and `neoforge/src/main` over `src/main`, then redo the list above.
