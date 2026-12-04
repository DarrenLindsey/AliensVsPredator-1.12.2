/**
 * Shell syncing: a port of <b>Sync</b> by iChun (https://github.com/iChun/Sync, Minecraft 1.12.2) to NeoForge 1.21.1,
 * built into AliensVsPredator as Weyland-Yutani cloning tech.
 * <p>
 * Sync is Copyright (C) iChun and its contributors and licensed under the GNU Lesser General Public License v3.
 * The classes in this package and its subpackages are derived from it and are distributed under the same licence;
 * the licence texts ship in the jar under META-INF/licenses/sync/. Main changes from the original:
 * <ul>
 *   <li>NeoForge 1.21.1 APIs throughout: separate blocks instead of one metadata block, block entities only on the
 *       lower (Shell Constructor/Storage) or front (Treadmill) block, payloads through iChunUtil 1.21's PacketChannel,
 *       chunk tickets through a NeoForge TicketController, settings in AvP's avp-server.toml ("sync").</li>
 *   <li>Shells are keyed by player UUID instead of name.</li>
 *   <li>Death resync cancels the death and drops the dying body's inventory, instead of reviving a dead player.</li>
 *   <li>Rendering rewritten for the 1.21 pipeline; the shell-printing reveal and the shell-shatter effect are
 *       re-implemented without OpenGL stencils or skin re-stitching.</li>
 *   <li>Waila/The One Probe and Morph integration, and hardcore recipes, are not ported.</li>
 * </ul>
 */
package org.avp.sync;
