package bonth.client.mixin;

import bonth.client.Badge;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.DisplayEntity;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * B de Bonth en los carteles de texto que ponen los servidores encima del jugador (cuando esconden el nombre normal).
 * El texto se arma una vez y se guarda; cada 2 s se vuelve a armar por si el jugador entro, salio o se movio.
 */
@Mixin(DisplayEntity.TextDisplayEntity.class)
public abstract class TextDisplayBadgeMixin {
    @Unique private int bonth$ver = Integer.MIN_VALUE;

    @Inject(method = "splitLines", at = @At("HEAD"), require = 0)
    private void bonth$fresh(CallbackInfoReturnable<?> cir) {
        int v = Badge.holoVer();
        if (bonth$ver != v) { bonth$ver = v; Badge.dropLines(this); }
    }

    @ModifyArg(method = "splitLines", at = @At(value = "INVOKE", target = "Lnet/minecraft/entity/decoration/DisplayEntity$TextDisplayEntity$LineSplitter;split(Lnet/minecraft/text/Text;I)Lnet/minecraft/entity/decoration/DisplayEntity$TextDisplayEntity$TextLines;"), index = 0, require = 0)
    private Text bonth$mark(Text t) {
        try { return Badge.holo((Entity) (Object) this, t); } catch (Throwable e) { return t; }
    }
}
