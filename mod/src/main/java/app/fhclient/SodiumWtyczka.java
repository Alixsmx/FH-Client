package app.fhclient;

import java.util.List;
import java.util.Set;
import net.fabricmc.loader.api.FabricLoader;
import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;
import org.spongepowered.asm.service.MixinService;

/** Poprawki do Sodium wchodzą tylko wtedy, gdy Sodium jest i ma dokładnie te części, które poprawiamy. Inna wersja działa po prostu bez nich. */
public final class SodiumWtyczka implements IMixinConfigPlugin {
	private static final String P = "net.caffeinemc.mods.sodium.client.render."; private boolean ok;
	private static boolean ma(String k, String... m) throws Exception { ClassNode n = MixinService.getService().getBytecodeProvider().getClassNode(k, false); for (String x : m) if (n.methods.stream().noneMatch(q -> q.name.equals(x)) && n.fields.stream().noneMatch(q -> q.name.equals(x))) return false; return true; }
	@Override public void onLoad(String pakiet) {
		try { ok = FabricLoader.getInstance().isModLoaded("sodium") && ma(P + "SodiumWorldRenderer", "setupTerrain", "lastProjectionMatrix") && ma(P + "chunk.RenderSectionManager", "needsUpdate", "update", "tickVisibleRenders", "onSectionRemoved", "scheduleRebuild") && ma(P + "viewport.Viewport", "frustum", "getTransform"); } catch (Throwable e) { ok = false; }
	}
	/** Dodatki, bez których reszta działa dalej: część Sodium, o którą chodzi, i metody, których potrzebują. */
	private static final java.util.Map<String, String[]> DODATKI = java.util.Map.of("KolorMixin", new String[]{"sampleColor"}, "PaczkaMixin", new String[]{"size", "clear", "getIndexBufferSize"}, "PetlaMixin", new String[]{"render"}, "OdpinanieMixin", new String[]{"endTessellating"}, "ObszaryMixin", new String[]{"update", "regions"}, "XrayBudowaMixin", new String[]{"execute"});
	@Override public boolean shouldApplyMixin(String cel, String mixin) { if (mixin.endsWith(".IrisMixin")) try { return FabricLoader.getInstance().isModLoaded("iris") && ma(cel, "reload"); } catch (Throwable e) { return false; } if (!ok) return false; String[] m = DODATKI.get(mixin.substring(mixin.lastIndexOf('.') + 1)); try { return m == null || ma(cel, m); } catch (Throwable e) { return false; } }
	@Override public String getRefMapperConfig() { return null; }
	@Override public void acceptTargets(Set<String> a, Set<String> b) { }
	@Override public List<String> getMixins() { return null; }
	@Override public void preApply(String a, ClassNode b, String c, IMixinInfo d) { }
	@Override public void postApply(String a, ClassNode b, String c, IMixinInfo d) { }
}
