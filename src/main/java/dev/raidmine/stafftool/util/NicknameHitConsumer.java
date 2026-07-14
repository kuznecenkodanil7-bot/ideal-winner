package dev.raidmine.stafftool.util;

import net.minecraft.client.font.Alignment;
import net.minecraft.client.font.DrawnTextConsumer;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.ScreenRect;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import org.joml.Matrix3x2f;
import org.joml.Vector2f;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Finds the actual word under the mouse even when the chat component has no click event. */
public final class NicknameHitConsumer implements DrawnTextConsumer {
    private static final int LINE_HEIGHT = 9;
    private static final Transformation DEFAULT_TRANSFORMATION = new Transformation(new Matrix3x2f());

    private final TextRenderer textRenderer;
    private final int clickX;
    private final int clickY;
    private Transformation transformation = DEFAULT_TRANSFORMATION;
    private String nickname;

    public NicknameHitConsumer(TextRenderer textRenderer, int clickX, int clickY) {
        this.textRenderer = textRenderer;
        this.clickX = clickX;
        this.clickY = clickY;
    }

    @Override
    public Transformation getTransformation() {
        return transformation;
    }

    @Override
    public void setTransformation(Transformation transformation) {
        this.transformation = transformation;
    }

    @Override
    public void text(Alignment alignment, int x, int y, Transformation transformation, OrderedText text) {
        if (nickname != null) {
            return;
        }
        ScreenRect scissor = transformation.scissor();
        if (scissor != null && !scissor.contains(clickX, clickY)) {
            return;
        }

        Vector2f local = transformation.pose()
                .invert(new Matrix3x2f())
                .transformPosition(new Vector2f(clickX, clickY));
        int adjustedX = alignment.getAdjustedX(x, textRenderer, text);
        if (local.y < y || local.y >= y + LINE_HEIGHT) {
            return;
        }

        List<Piece> pieces = new ArrayList<>();
        StringBuilder line = new StringBuilder();
        final float[] cursor = {adjustedX};
        text.accept((index, style, codePoint) -> {
            String character = new String(Character.toChars(codePoint));
            int charStart = line.length();
            line.append(character);
            float advance = textRenderer.getTextHandler().getWidth(OrderedText.styled(codePoint, style));
            pieces.add(new Piece(charStart, line.length(), cursor[0], cursor[0] + advance, style));
            cursor[0] += advance;
            return true;
        });

        for (Piece piece : pieces) {
            if (local.x < piece.left() || local.x >= piece.right()) {
                continue;
            }
            Optional<String> styled = NicknameResolver.fromStyle(piece.style());
            if (styled.isPresent()) {
                nickname = styled.get();
                return;
            }
            NicknameResolver.fromClickedLine(line.toString(), piece.start(), piece.end())
                    .ifPresent(value -> nickname = value);
            return;
        }
    }

    @Override
    public void marqueedText(Text text, int x, int left, int right, int top, int bottom,
                             Transformation transformation) {
        int width = textRenderer.getWidth(text);
        int y = (top + bottom - LINE_HEIGHT) / 2 + 1;
        int adjustedX = Math.max(left, Math.min(right - width, x - width / 2));
        text(Alignment.LEFT, adjustedX, y, transformation, text.asOrderedText());
    }

    public Optional<String> nickname() {
        return Optional.ofNullable(nickname);
    }

    private record Piece(int start, int end, float left, float right, Style style) {
    }
}
