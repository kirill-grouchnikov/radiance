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
import org.pushingpixels.radiance.animation.api.interpolator.KeyFrames;
import org.pushingpixels.radiance.animation.api.interpolator.KeyTimes;
import org.pushingpixels.radiance.animation.api.interpolator.KeyValues;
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

    private static final int BRAIDS = 3;
    private static final int DEFAULT_DURATION = 1800;
    private static final TimelineEase ACROSS_EASING = new Spline(0.47f, 0f, 0.745f, 0.715f);
    private static final TimelineEase RETURN_EASING = new Spline(0.39f, 0.575f, 0.565f, 1f);
    private static final KeyFrames<Float> X_KEY_FRAMES = new KeyFrames<>(
            KeyValues.create(8.5f, 0f, -8.5f, 0f, 8.5f),
            new KeyTimes(0f, 0.25f, 0.5f, 0.75f, 1f),
            ACROSS_EASING, RETURN_EASING, ACROSS_EASING, RETURN_EASING);
    private static final KeyFrames<Float> Y_KEY_FRAMES = new KeyFrames<>(
            KeyValues.create(4.75f, 0f, -4.75f, 0f, 4.75f),
            new KeyTimes(0f, 0.25f, 0.5f, 0.75f, 1.0f),
            ACROSS_EASING, RETURN_EASING, ACROSS_EASING, RETURN_EASING);

    private final float[] xOffsets = {8.5f, 8.5f, 8.5f};
    private final float[] yOffsets = {4.75f, 4.75f, 4.75f};
    private SwingRepaintTimeline[] xOffsetTimelines;
    private SwingRepaintTimeline[] yOffsetTimelines;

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
        if (this.xOffsetTimelines != null) return;

        this.xOffsetTimelines = new SwingRepaintTimeline[BRAIDS];
        for (int index = 0; index < BRAIDS; index++) {
            final int offsetIndex = index;
            this.xOffsetTimelines[index] = SwingRepaintTimeline.repaintBuilder(this)
                    .addPropertyToInterpolate(
                            Timeline.<Float>property("xOffset" + index)
                                    .getWith((obj, fieldName) -> xOffsets[offsetIndex])
                                    .setWith((obj, fieldName, value) -> xOffsets[offsetIndex] = value)
                                    .goingThrough(X_KEY_FRAMES))
                    .setEase(new Linear())
                    .setDuration(this.duration)
                    .build();
        }

        this.yOffsetTimelines = new SwingRepaintTimeline[BRAIDS];
        for (int index = 0; index < BRAIDS; index++) {
            final int offsetIndex = index;
            this.yOffsetTimelines[index] = SwingRepaintTimeline.repaintBuilder(this)
                    .addPropertyToInterpolate(
                            Timeline.<Float>property("yOffset" + index)
                                    .getWith((obj, fieldName) -> yOffsets[offsetIndex])
                                    .setWith((obj, fieldName, value) -> yOffsets[offsetIndex] = value)
                                    .goingThrough(Y_KEY_FRAMES))
                    .setEase(new Linear())
                    .setDuration(this.duration / 2)
                    .build();
        }

        SwingRepaintTimeline[] xAnimations = this.xOffsetTimelines;
        SwingRepaintTimeline[] yAnimations = this.yOffsetTimelines;
        SwingUtilities.invokeLater(() -> {
            if (BraidSpinner.this.isDisplayable() &&
                    BraidSpinner.this.xOffsetTimelines == xAnimations &&
                    BraidSpinner.this.yOffsetTimelines == yAnimations) {
                for (int index = 0; index < xAnimations.length; index++) {
                    int initialOffset = index * BraidSpinner.this.duration / BRAIDS;
                    xAnimations[index].playLoopSkipping(RepeatBehavior.LOOP, initialOffset);
                }
                for (int index = 0; index < yAnimations.length; index++) {
                    int initialOffset = (int) ((((float) index / BRAIDS + 0.375f) % 0.5f) *
                            BraidSpinner.this.duration);
                    yAnimations[index].playLoopSkipping(RepeatBehavior.LOOP, initialOffset);
                }
            }
        });
    }

    @Override
    protected void stopAnimations() {
        if (this.xOffsetTimelines != null) {
            for (SwingRepaintTimeline timeline : this.xOffsetTimelines) {
                timeline.abort();
            }
            this.xOffsetTimelines = null;
        }
        if (this.yOffsetTimelines != null) {
            for (SwingRepaintTimeline timeline : this.yOffsetTimelines) {
                timeline.abort();
            }
            this.yOffsetTimelines = null;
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
                        graphics1X.fill(new Ellipse2D.Float(
                                center + xOffsets[index] * scale - radius,
                                centerY + yOffsets[index] * scale - radius,
                                radius * 2f, radius * 2f));
                    }
                });

        graphics.dispose();
    }
}