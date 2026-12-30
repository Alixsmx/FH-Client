package app.fhclient;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.pipeline.TextureTarget;
import com.mojang.blaze3d.platform.GlStateManager.DestFactor;
import com.mojang.blaze3d.platform.GlStateManager.SourceFactor;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;

/** Obraz HUD-u na karcie graficznej (Minecraft 1.21 - 1.21.1). */
public final class HudGl {
	private static TextureTarget cel; private static VertexBuffer siatka; private static boolean pusta = true;
	public static RenderTarget cel() { return cel; }
	static void zacznij(int w, int h) { if (cel == null) { cel = new TextureTarget(w, h, true, Minecraft.ON_OSX); cel.setClearColor(0, 0, 0, 0); } else if (cel.width != w || cel.height != h) cel.resize(w, h, Minecraft.ON_OSX); cel.clear(Minecraft.ON_OSX); cel.bindWrite(true); }
	static void skoncz() { Minecraft.getInstance().getMainRenderTarget().bindWrite(true); RenderSystem.defaultBlendFunc(); }
	static void siatka(float[] p, int n, int w, int h, float s) {
		pusta = n == 0; if (pusta) return; if (siatka == null) siatka = new VertexBuffer(VertexBuffer.Usage.DYNAMIC); BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX);
		for (int i = 0; i < n; i++) { float x0 = p[i * 4], y0 = p[i * 4 + 1], x1 = p[i * 4 + 2], y1 = p[i * 4 + 3]; b.addVertex(x0 / s, y0 / s, 0).setUv(x0 / w, 1 - y0 / h); b.addVertex(x0 / s, y1 / s, 0).setUv(x0 / w, 1 - y1 / h); b.addVertex(x1 / s, y1 / s, 0).setUv(x1 / w, 1 - y1 / h); b.addVertex(x1 / s, y0 / s, 0).setUv(x1 / w, 1 - y0 / h); }
		siatka.bind(); siatka.upload(b.buildOrThrow()); VertexBuffer.unbind();
	}
	static void poloz() {
		if (pusta) return; RenderSystem.enableBlend(); RenderSystem.blendFuncSeparate(SourceFactor.ONE, DestFactor.ONE_MINUS_SRC_ALPHA, SourceFactor.ZERO, DestFactor.ONE); RenderSystem.disableDepthTest(); RenderSystem.depthMask(false); RenderSystem.setShaderColor(1, 1, 1, 1); RenderSystem.setShaderTexture(0, cel.getColorTextureId());
		siatka.bind(); siatka.drawWithShader(RenderSystem.getModelViewMatrix(), RenderSystem.getProjectionMatrix(), GameRenderer.getPositionTexShader()); VertexBuffer.unbind(); RenderSystem.depthMask(true); RenderSystem.enableDepthTest(); RenderSystem.defaultBlendFunc(); RenderSystem.disableBlend();
	}
}
