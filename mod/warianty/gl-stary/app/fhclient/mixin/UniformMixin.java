package app.fhclient.mixin;

import app.fhclient.PamiecGl;
import com.mojang.blaze3d.shaders.Uniform;
import java.nio.FloatBuffer;
import java.nio.IntBuffer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Gra przy każdym rysowaniu wysyła shaderowi wszystkie liczby od nowa: kamerę, mgłę, kolor. Wysyłamy tylko te, które się zmieniły. */
@Mixin(Uniform.class)
abstract class UniformMixin {
	@Shadow @Final private int type, count; @Shadow @Final private IntBuffer intValues; @Shadow @Final private FloatBuffer floatValues; @Shadow private int location;
	@Unique private int[] fhclient$bylo; @Unique private int fhclient$miejsce;
	@Unique private int fhclient$wartosc(int i) { return type <= 3 ? intValues.get(i) : Float.floatToRawIntBits(floatValues.get(i)); }
	@Inject(method = "upload", at = @At("HEAD"), cancellable = true) private void fhclient$tylkoZmiany(CallbackInfo ci) {
		if (PamiecGl.wylaczona() || (type <= 3 ? intValues : floatValues) == null) { fhclient$bylo = null; return; } int[] b = fhclient$bylo; boolean inne = b == null || fhclient$miejsce != location; if (b == null) fhclient$bylo = b = new int[count]; fhclient$miejsce = location;
		for (int i = 0; i < b.length; i++) { int v = fhclient$wartosc(i); if (b[i] != v) { b[i] = v; inne = true; } } if (!inne) ci.cancel();
	}
}
