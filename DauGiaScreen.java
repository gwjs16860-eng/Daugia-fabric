package vn.daugia;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class DauGiaScreen extends Screen {
    private EditBox item, seconds, min;

    DauGiaScreen() { super(Component.literal("DauGia")); }

    private EditBox box(int y, String value) {
        EditBox b = new EditBox(font, width / 2 - 40, y, 140, 18, Component.empty());
        b.setValue(value);
        return addRenderableWidget(b);
    }

    private void button(String label, int x, int y, Button.OnPress action) {
        addRenderableWidget(Button.builder(Component.literal(label), action).bounds(x, y, 98, 20).build());
    }

    @Override
    protected void init() {
        var a = DauGiaMod.AUCTION;
        item = box(70, "Elytra");
        seconds = box(94, "60");
        min = box(118, "0");
        button("Cộng dồn: " + (a.accumulate ? "Bật" : "Tắt"), width / 2 - 49, 144, b -> {
            a.accumulate = !a.accumulate;
            b.setMessage(Component.literal("Cộng dồn: " + (a.accumulate ? "Bật" : "Tắt")));
        });
        button("Bắt đầu", width / 2 - 100, 170, b -> {
            if (a.running) { DauGiaMod.say("Đang có phiên, hãy kết thúc trước."); return; }
            try {
                int s = Integer.parseInt(seconds.getValue().trim());
                var typed = Auction.parse("Bạn nhận được $" + min.getValue().trim() + " từ x");
                if (typed == null) throw new NumberFormatException();
                long m = typed.amount();
                if (s <= 0 || m < 0) throw new NumberFormatException();
                a.start(item.getValue(), s, m, System.currentTimeMillis());
                DauGiaMod.say("Bắt đầu đấu giá " + a.item + " trong " + s + " giây.");
                onClose();
            } catch (NumberFormatException e) {
                DauGiaMod.say("Thời gian hoặc giá tối thiểu không hợp lệ.");
            }
        });
        String[] labels = {"10s", "1p", "1p30", "5p"};
        String[] values = {"10", "60", "90", "300"};
        for (int i = 0; i < labels.length; i++) {
            String v = values[i];
            addRenderableWidget(Button.builder(Component.literal(labels[i]), b -> seconds.setValue(v))
                    .bounds(width / 2 - 100 + i * 51, 194, 47, 20).build());
        }
        button("Kết thúc", width / 2 + 2, 170, b -> DauGiaMod.finish());
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float delta) {
        super.render(g, mouseX, mouseY, delta);
        var a = DauGiaMod.AUCTION;
        g.drawCenteredString(font, "DauGia", width / 2, 12, 0xFFFFC24A);
        g.drawCenteredString(font, "IP: Kingmc.vn", width / 2, 26, 0xFF4EE08A);
        g.drawCenteredString(font, "builder by: @Capycutez", width / 2, 40, 0xFFF08CF0);
        g.drawString(font, "Vật phẩm", width / 2 - 110, 75, 0xFFFFFFFF);
        g.drawString(font, "Số giây", width / 2 - 110, 99, 0xFFFFFFFF);
        g.drawString(font, "Giá tối thiểu", width / 2 - 110, 123, 0xFFFFFFFF);
        if (a.running) g.drawCenteredString(font, "Còn " + a.secondsLeft(System.currentTimeMillis()) + "s | "
                + (a.leader == null ? "chưa có giá" : a.leader + " $" + Auction.fmt(a.best)), width / 2, 220, 0xFFFFFFFF);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
