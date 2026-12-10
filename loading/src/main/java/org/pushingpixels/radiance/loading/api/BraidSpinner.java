/*
 * Copyright (c) 2005-2026 Radiance Kirill Grouchnikov. All Rights Reserved.
 *
 * Redistribution and use in source and binary forms, with or without
 * modification, are permitted provided that the following conditions are met:
 *
 *  o Redistributions of source code must retain the above copyright notice,
 *    this list of conditions and the following disclaimer.
 *
 *  o Redistributions in binary form must reproduce the above copyright notice,
 *    this list of conditions and the following disclaimer in the documentation
 *    and/or other materials provided with the distribution.
 *
 *  o Neither the name of the copyright holder nor the names of
 *    its contributors may be used to endorse or promote products derived
 *    from this software without specific prior written permission.
 *
 * THIS SOFTWARE IS PROVIDED BY THE COPYRIGHT HOLDERS AND CONTRIBUTORS "AS IS"
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO,
 * THE IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR
 * PURPOSE ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR
 * CONTRIBUTORS BE LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL,
 * EXEMPLARY, OR CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO,
 * PROCUREMENT OF SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS;
 * OR BUSINESS INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY,
 * WHETHER IN CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE
 * OR OTHERWISE) ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE,
 * EVEN IF ADVISED OF THE POSSIBILITY OF SUCH DAMAGE.
 */
package org.pushingpixels.radiance.loading.api;

import org.pushingpixels.radiance.animation.api.Timeline;
import org.pushingpixels.radiance.animation.api.Timeline.RepeatBehavior;
import org.pushingpixels.radiance.animation.api.ease.Linear;
import org.pushingpixels.radiance.animation.api.ease.Spline;
import org.pushingpixels.radiance.animation.api.ease.TimelineEase;
import org.pushingpixels.radiance.animation.api.swing.SwingRepaintTimeline;
import org.pushingpixels.radiance.common.api.RadianceCommonCortex;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Ellipse2D;

/**
 * A Swing component that renders an animated braid spinner of three traveling dots.
 *
 * <p>This is a migration of the {@code Braid} composable from the Aurora loading
 * module. This is a modified version of the original source code by Jakub Krehel
 * available under the MIT license.</p>
 *
 * @author Kirill Grouchnikov
 */
public class BraidSpinner extends BaseSpinner {

    private static final int DEFAULT_DURATION = 1800;
    private static final float[] KEY_TIMES = {0f, 0.25f, 0.5f, 0.75f, 1f};
    private static final float[] X_VALUES = {8.5f, 0f, -8.5f, 0f, 8.5f};
    private static final float[] Y_VALUES = {4.75f, 0f, -4.75f, 0f, 4.75f};
    private static final TimelineEase ACROSS_EASING = new Spline(0.47f, 0f, 0.745f, 0.715f);
    private static final TimelineEase RETURN_EASING = new Spline(0.39f, 0.575f, 0.565f, 1f);
    private static final TimelineEase[] EASINGS = {
            ACROSS_EASING, RETURN_EASING, ACROSS_EASING, RETURN_EASING
    };

    private float progress;
    private SwingRepaintTimeline timeline;

    /** Creates a braid spinner with the default color and duration. */
    public BraidSpinner() {
        this(Color.BLACK, DEFAULT_DURATION);
    }

    /**
     * Creates a braid spinner with the specified color and default duration.
     *
     * @param color the color of the spinner
     */
    public BraidSpinner(Color color) {
        this(color, DEFAULT_DURATION);
    }

    /**
     * Creates a braid spinner with the specified color and duration.
     *
     * @param color the color of the spinner
     * @param duration the duration of one full animation cycle in milliseconds
     */
    public BraidSpinner(Color color, int duration) {
        super(color, duration);
    }

    @Override
    protected void startAnimations() {
        if (this.timeline != null && !this.timeline.isDone()) return;

        this.timeline = SwingRepaintTimeline.repaintBuilder(this)
                .addPropertyToInterpolate(
                        Timeline.<Float>property("progress")
                                .getWith((obj, fieldName) -> progress)
                                .setWith((obj, fieldName, value) -> progress = value)
                                .from(0f).to(1f))
                .setEase(new Linear())
                .setDuration(this.duration)
                .build();

        SwingUtilities.invokeLater(() -> {
            if (BraidSpinner.this.isDisplayable()) {
                timeline.playLoop(RepeatBehavior.LOOP);
            }
        });
    }

    @Override
    protected void stopAnimations() {
        if (this.timeline != null) {
            this.timeline.abort();
            this.timeline = null;
        }
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);

        int width = getWidth();
        int height = getHeight();
        if (width <= 0 || height <= 0) return;

        Graphics2D graphics = (Graphics2D) g.create();
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL,
                RenderingHints.VALUE_STROKE_PURE);

        RadianceCommonCortex.paintAtScale1x(graphics, 0, 0, width, height,
                (graphics1X, x, y, scaledWidth, scaledHeight, scaleFactor) -> {
                    int dim = Math.min(scaledWidth, scaledHeight);
                    int dx = (scaledWidth - dim) / 2;
                    int dy = (scaledHeight - dim) / 2;
                    float scale = dim / 24f;
                    float center = dx + dim / 2f;
                    float centerY = dy + dim / 2f;
                    float radius = 2.25f * scale;

                    graphics1X.setColor(color);
                    for (int index = 0; index < 3; index++) {
                        float xOffset = SpinnerAnimationUtils.interpolate(
                                SpinnerAnimationUtils.wrap(progress + index / 3f),
                                KEY_TIMES, X_VALUES, EASINGS);
                        float phase = (index / 3f + 0.375f) % 0.5f;
                        float yProgress = SpinnerAnimationUtils.wrap(2f * progress + 2f * phase);
                        float yOffset = SpinnerAnimationUtils.interpolate(
                                yProgress, KEY_TIMES, Y_VALUES, EASINGS);
                        graphics1X.fill(new Ellipse2D.Float(
                                center + xOffset * scale - radius,
                                centerY + yOffset * scale - radius,
                                radius * 2f, radius * 2f));
                    }
                });

        graphics.dispose();
    }
}