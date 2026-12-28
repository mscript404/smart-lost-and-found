
package lostfound.ui.dashboard;

import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.geometry.VPos;
import javafx.scene.Node;
import javafx.scene.canvas.Canvas;
import javafx.scene.canvas.GraphicsContext;
import javafx.scene.control.Tooltip;
import javafx.scene.paint.Color;
import javafx.scene.shape.ArcType;
import javafx.scene.shape.StrokeLineCap;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.TextAlignment;
import javafx.util.Duration;

public class ReturnRateGauge {

    private static final double SIZE = 250;
    private static final double CENTER = SIZE / 2;
    private static final double RING_RADIUS = 83;
    private static final double RING_WIDTH = 19;

    private static final Color TRACK =
            Color.web("#edf0eb");

    private static final Color SAGE =
            Color.web("#829b83");

    private static final Color NAVY =
            Color.web("#263449");

    private static final Color MUTED =
            Color.web("#8994a4");

    private Canvas canvas = new Canvas(SIZE, SIZE);

    private DoubleProperty shown =
            new SimpleDoubleProperty(0);

    private Tooltip tooltip =
            new Tooltip("No data yet");

    private Timeline timeline;

    public ReturnRateGauge() {

        shown.addListener((obs, oldValue, newValue) -> draw());

        Tooltip.install(canvas, tooltip);

        draw();
    }

    public Node getNode() {
        return canvas;
    }

    // Animates the gauge from zero to the new rate
    public void setRate(double rate, int returned, int found) {

        double target = Math.max(0, Math.min(1, rate));

        tooltip.setText(
                returned + " of " + found
                + " found items were returned"
        );

        if (timeline != null) {
            timeline.stop();
        }

        shown.set(0);

        timeline = new Timeline(
                new KeyFrame(
                        Duration.ZERO,
                        new KeyValue(shown, 0)
                ),
                new KeyFrame(
                        Duration.millis(900),
                        new KeyValue(
                                shown,
                                target,
                                Interpolator.EASE_BOTH
                        )
                )
        );

        timeline.play();
    }

    private void draw() {

        GraphicsContext gc = canvas.getGraphicsContext2D();

        gc.clearRect(0, 0, SIZE, SIZE);

        double value = shown.get();

        double diameter = RING_RADIUS * 2;
        double left = CENTER - RING_RADIUS;

        // Background track
        gc.setLineWidth(RING_WIDTH);
        gc.setLineCap(StrokeLineCap.ROUND);
        gc.setStroke(TRACK);

        gc.strokeArc(
                left,
                left,
                diameter,
                diameter,
                90,
                -360,
                ArcType.OPEN
        );

        // Progress arc
        double sweep = 360 * value;

        if (sweep > 0) {

            gc.setStroke(colorFor(value));
            gc.setLineCap(StrokeLineCap.ROUND);

            gc.strokeArc(
                    left,
                    left,
                    diameter,
                    diameter,
                    90,
                    -sweep,
                    ArcType.OPEN
            );
        }

        // Center percentage
        gc.setTextAlign(TextAlignment.CENTER);
        gc.setTextBaseline(VPos.CENTER);

        gc.setFill(NAVY);

        gc.setFont(
                Font.font(
                        "System",
                        FontWeight.BOLD,
                        39
                )
        );

        gc.fillText(
                Math.round(value * 100) + "%",
                CENTER,
                CENTER - 9
        );

        // Center description
        gc.setFill(MUTED);

        gc.setFont(
                Font.font(
                        "System",
                        FontWeight.NORMAL,
                        13
                )
        );

        gc.fillText(
                "returned",
                CENTER,
                CENTER + 24
        );
    }

    private Color colorFor(double value) {

        if (value >= 0.66) {
            return SAGE;
        }

        if (value >= 0.33) {
            return Color.web("#d5a45f");
        }

        return Color.web("#c97979");
    }
}
