package mods.Hileb.optirefine.validation;

import mods.Hileb.optirefine.optifine.Config;
import net.minecraft.block.Block;
import net.minecraft.block.state.IBlockState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.renderer.RenderHelper;
import net.minecraft.client.renderer.texture.ITextureObject;
import net.minecraft.client.renderer.tileentity.TileEntityRendererDispatcher;
import net.minecraft.entity.Entity;
import net.minecraft.init.Blocks;
import net.minecraft.tileentity.TileEntitySign;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.text.TextComponentString;
import net.optifine.shaders.Shaders;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

final class SignRenderContracts {
    private static final ResourceLocation BOARD = new ResourceLocation("textures/entity/sign.png");
    private static final ResourceLocation FONT = new ResourceLocation("textures/font/ascii.png");

    private SignRenderContracts() {}

    static void verify(Minecraft mc) {
        Entity view = mc.getRenderViewEntity();
        TileEntityRendererDispatcher dispatcher = TileEntityRendererDispatcher.instance;
        double viewZ = view.posZ, dispatcherZ = dispatcher.entityZ, playerZ = TileEntityRendererDispatcher.staticPlayerZ;
        BlockPos pos = view.getPosition().up(3);
        IBlockState previous = mc.world.getBlockState(pos);
        boolean zoom = Config.zoomMode, shadow = Shaders.isShadowPass;
        boolean lighting = GL11.glIsEnabled(GL11.GL_LIGHTING), rescale = GL11.glIsEnabled(GL12.GL_RESCALE_NORMAL);
        int texture = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        try {
            for (Block block : new Block[]{Blocks.STANDING_SIGN, Blocks.WALL_SIGN}) {
                mc.world.setBlockState(pos, block.getDefaultState(), 2);
                TileEntitySign sign = (TileEntitySign) mc.world.getTileEntity(pos);
                sign.signText[0] = new TextComponentString("Sign");
                Config.zoomMode = false;
                Shaders.isShadowPass = false;
                draw(mc, sign, 3, -1, FONT);
                // Keep the same tile loaded while crossing the dispatcher's 64-block limit.
                draw(mc, sign, 65, -1, null);
                draw(mc, sign, 63, -1, BOARD);
                sign.lineBeingEdited = 0;
                draw(mc, sign, 63, -1, FONT);
                sign.lineBeingEdited = -1;
                Config.zoomMode = true;
                draw(mc, sign, 63, -1, FONT);
                Config.zoomMode = false;
                if (Config.isShaders()) {
                    Shaders.isShadowPass = true;
                    draw(mc, sign, 3, -1, BOARD);
                    Shaders.isShadowPass = false;
                }
                draw(mc, sign, 3, 0, new ResourceLocation("textures/blocks/destroy_stage_0.png"));
                draw(mc, sign, 63, 9, new ResourceLocation("textures/blocks/destroy_stage_9.png"));
                draw(mc, sign, 3, -1, FONT);
            }
        } finally {
            view.posZ = viewZ;
            dispatcher.entityZ = dispatcherZ;
            TileEntityRendererDispatcher.staticPlayerZ = playerZ;
            Config.zoomMode = zoom;
            Shaders.isShadowPass = shadow;
            if (!lighting) RenderHelper.disableStandardItemLighting();
            if (!rescale) GlStateManager.disableRescaleNormal();
            GlStateManager.bindTexture(texture);
            mc.world.setBlockState(pos, previous, 2);
        }
    }

    private static void draw(Minecraft mc, TileEntitySign sign, int distance, int stage, ResourceLocation expected) {
        TileEntityRendererDispatcher dispatcher = TileEntityRendererDispatcher.instance;
        double z = sign.getPos().getZ() + 0.5 - distance;
        mc.getRenderViewEntity().posZ = z;
        dispatcher.entityZ = z;
        TileEntityRendererDispatcher.staticPlayerZ = z;
        int depth = GL11.glGetInteger(GL11.GL_TEXTURE_STACK_DEPTH);
        GlStateManager.bindTexture(0);
        dispatcher.render(sign, 0.0F, stage);
        // With lettering visible the last draw uses the font, otherwise the board or crack texture remains bound.
        int bound = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
        ITextureObject texture = expected == null ? null : mc.getTextureManager().getTexture(expected);
        if ((expected == null ? bound != 0 : texture == null || bound != texture.getGlTextureId())
                || GL11.glGetInteger(GL11.GL_TEXTURE_STACK_DEPTH) != depth) {
            throw new AssertionError(sign.getBlockType() + " at distance " + distance + ", stage " + stage
                    + " expected " + expected + " and a balanced texture matrix, got texture " + bound);
        }
    }
}
