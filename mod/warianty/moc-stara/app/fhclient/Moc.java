package app.fhclient;

import net.minecraft.client.player.LocalPlayer;

/** Czy gracz ma na serwerze OP. */
final class Moc { static boolean op(LocalPlayer p) { return p.hasPermissions(2); } }
