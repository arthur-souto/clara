package io.github.arthursouto.claraapi.messaging.infrastructure.adapter.out.image;

import io.github.arthursouto.claraapi.messaging.application.port.out.ConversationImage;
import io.github.arthursouto.claraapi.messaging.domain.model.Channel;
import io.github.arthursouto.claraapi.messaging.domain.model.ChatMessage;
import io.github.arthursouto.claraapi.messaging.domain.model.ConversationSession;
import io.github.arthursouto.claraapi.scheduling.domain.model.Shift;
import java.awt.Color;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.time.Clock;
import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import javax.imageio.ImageIO;

/** Draws the conversation with the look of the channel it happened in. */
public class PngConversationImage implements ConversationImage {

    private static final int WIDTH = 720;
    private static final int MARGIN = 20;
    private static final int PADDING = 12;
    private static final int TEXT_WIDTH = 480;
    private static final int PHOTO_SIZE = 320;
    private static final int LINE = 22;
    private static final int HEADER = 84;

    private static final Font TEXT = new Font(Font.SANS_SERIF, Font.PLAIN, 16);
    private static final Font SMALL = new Font(Font.SANS_SERIF, Font.PLAIN, 12);
    private static final Font TITLE = new Font(Font.SANS_SERIF, Font.BOLD, 20);
    private static final Color INK = new Color(0x11, 0x1B, 0x21);
    private static final Color FADED = new Color(0x66, 0x77, 0x81);
    private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm:ss");

    private record Style(String name, Color header, Color background, Color company, Color customer) {
    }

    private static final Style TELEGRAM = new Style("Telegram", new Color(0x51, 0x7D, 0xA2),
            new Color(0xD5, 0xE2, 0xEB), new Color(0xEF, 0xFD, 0xDE), Color.WHITE);
    private static final Style WHATSAPP = new Style("WhatsApp", new Color(0x00, 0x80, 0x69),
            new Color(0xEF, 0xEA, 0xE2), new Color(0xD9, 0xFD, 0xD3), Color.WHITE);

    /** A message already measured; a day separator has no message. */
    private record Block(ChatMessage message, List<String> lines, BufferedImage photo, String foot, String day,
            int width, int height) {
    }

    private final String companyName;
    private final Clock clock;

    public PngConversationImage(String companyName, Clock clock) {
        this.companyName = companyName;
        this.clock = clock;
    }

    // One at a time: a long conversation makes a large picture.
    @Override
    public synchronized byte[] png(
            ConversationSession session, List<ChatMessage> messages, long earlier, Map<String, byte[]> photos) {
        Style style = messages.getLast().channel() == Channel.WHATSAPP ? WHATSAPP : TELEGRAM;
        List<Block> blocks = measure(messages, photos);
        int height = HEADER + MARGIN + (earlier > 0 ? 28 : 0)
                + blocks.stream().mapToInt(block -> block.height() + 10).sum() + 48;

        BufferedImage image = new BufferedImage(WIDTH, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = image.createGraphics();
        try {
            smooth(graphics);
            fill(graphics, style.background(), 0, 0, WIDTH, height);
            header(graphics, style, session);
            int y = HEADER + MARGIN;
            if (earlier > 0) {
                centered(graphics, earlier + " mensagens anteriores não aparecem nesta imagem", y + 14);
                y += 28;
            }
            for (Block block : blocks) {
                if (block.message() == null) {
                    centered(graphics, block.day(), y + 16);
                } else {
                    bubble(graphics, style, block, y);
                }
                y += block.height() + 10;
            }
            centered(graphics, "Registro do sistema de " + companyName + ", gerado em "
                    + ZonedDateTime.now(clock).format(DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm")), y + 26);
        } finally {
            graphics.dispose();
        }
        try (ByteArrayOutputStream bytes = new ByteArrayOutputStream()) {
            ImageIO.write(image, "png", bytes);
            return bytes.toByteArray();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private void header(Graphics2D graphics, Style style, ConversationSession session) {
        fill(graphics, style.header(), 0, 0, WIDTH, HEADER);
        graphics.setColor(Color.WHITE);
        graphics.setFont(TITLE);
        graphics.drawString(session.customerName() + "  " + session.phone(), MARGIN, 36);
        graphics.setFont(SMALL.deriveFont(14f));
        graphics.drawString(style.name() + " · Agendamento nº " + session.appointment() + " · "
                + session.date().format(DAY) + ", "
                + (session.shift() == Shift.MORNING ? "manhã" : "tarde"), MARGIN, 62);
    }

    private List<Block> measure(List<ChatMessage> messages, Map<String, byte[]> photos) {
        BufferedImage scratch = new BufferedImage(1, 1, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = scratch.createGraphics();
        try {
            smooth(graphics);
            FontMetrics text = graphics.getFontMetrics(TEXT);
            FontMetrics small = graphics.getFontMetrics(SMALL);
            List<Block> blocks = new ArrayList<>();
            LocalDate current = null;
            for (ChatMessage message : messages) {
                ZonedDateTime at = message.at().atZone(clock.getZone());
                if (!at.toLocalDate().equals(current)) {
                    current = at.toLocalDate();
                    blocks.add(new Block(null, List.of(), null, null, current.format(DAY), 0, 24));
                }
                BufferedImage photo = photo(message, photos);
                String body = message.location() != null
                        ? "Localização: " + message.location().latitude() + ", " + message.location().longitude()
                        : message.photoId() != null ? (photo == null ? "[foto não disponível]" : "") : message.text();
                List<String> lines = body.isEmpty() ? List.of() : wrap(body, text);
                String foot = at.format(TIME) + (message.delivered() ? "" : " · não entregue");
                int width = Math.max(
                        lines.stream().mapToInt(text::stringWidth).max().orElse(0),
                        Math.max(small.stringWidth(foot), photo == null ? 0 : photo.getWidth()));
                int height = PADDING * 2 + lines.size() * LINE + (photo == null ? 0 : photo.getHeight()) + 16;
                blocks.add(new Block(message, lines, photo, foot, null, width + PADDING * 2, height));
            }
            return blocks;
        } finally {
            graphics.dispose();
        }
    }

    // The company on the right, as the company sees its own conversation.
    private void bubble(Graphics2D graphics, Style style, Block block, int y) {
        boolean company = block.message().fromCompany();
        int x = company ? WIDTH - MARGIN - block.width() : MARGIN;
        graphics.setColor(company ? style.company() : style.customer());
        graphics.fillRoundRect(x, y, block.width(), block.height(), 18, 18);
        int line = y + PADDING;
        if (block.photo() != null) {
            graphics.drawImage(block.photo(), x + PADDING, line, null);
            line += block.photo().getHeight();
        }
        graphics.setColor(INK);
        graphics.setFont(TEXT);
        for (String text : block.lines()) {
            graphics.drawString(text, x + PADDING, line + 16);
            line += LINE;
        }
        graphics.setColor(FADED);
        graphics.setFont(SMALL);
        graphics.drawString(block.foot(),
                x + block.width() - PADDING - graphics.getFontMetrics().stringWidth(block.foot()), line + 14);
    }

    private static BufferedImage photo(ChatMessage message, Map<String, byte[]> photos) {
        byte[] content = message.photoId() == null ? null : photos.get(message.photoId());
        if (content == null) {
            return null;
        }
        try {
            BufferedImage source = ImageIO.read(new ByteArrayInputStream(content));
            if (source == null) {
                return null;
            }
            double scale = Math.min(1, (double) PHOTO_SIZE / Math.max(source.getWidth(), source.getHeight()));
            BufferedImage scaled = new BufferedImage(Math.max(1, (int) (source.getWidth() * scale)),
                    Math.max(1, (int) (source.getHeight() * scale)), BufferedImage.TYPE_INT_RGB);
            Graphics2D graphics = scaled.createGraphics();
            graphics.setRenderingHint(
                    RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            graphics.drawImage(source, 0, 0, scaled.getWidth(), scaled.getHeight(), null);
            graphics.dispose();
            return scaled;
        } catch (IOException exception) {
            return null;
        }
    }

    /** Breaks on spaces, and inside a word only when it is wider than the bubble. */
    private static List<String> wrap(String text, FontMetrics metrics) {
        List<String> lines = new ArrayList<>();
        for (String paragraph : text.split("\n", -1)) {
            StringBuilder line = new StringBuilder();
            for (String word : paragraph.split(" ")) {
                String candidate = line.isEmpty() ? word : line + " " + word;
                if (metrics.stringWidth(candidate) <= TEXT_WIDTH) {
                    line = new StringBuilder(candidate);
                    continue;
                }
                if (!line.isEmpty()) {
                    lines.add(line.toString());
                }
                line = new StringBuilder();
                for (int symbol : word.codePoints().toArray()) {
                    if (metrics.stringWidth(line + Character.toString(symbol)) > TEXT_WIDTH) {
                        lines.add(line.toString());
                        line = new StringBuilder();
                    }
                    line.appendCodePoint(symbol);
                }
            }
            lines.add(line.toString());
        }
        return lines;
    }

    private static void centered(Graphics2D graphics, String text, int y) {
        graphics.setFont(SMALL);
        graphics.setColor(FADED);
        graphics.drawString(text, (WIDTH - graphics.getFontMetrics().stringWidth(text)) / 2, y);
    }

    private static void fill(Graphics2D graphics, Color color, int x, int y, int width, int height) {
        graphics.setColor(color);
        graphics.fillRect(x, y, width, height);
    }

    private static void smooth(Graphics2D graphics) {
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
    }
}
