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
 * AND ANY EXPRESS OR IMPLIED WARRANTIES, INCLUDING, BUT NOT LIMITED TO, THE
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR PURPOSE
 * ARE DISCLAIMED. IN NO EVENT SHALL THE COPYRIGHT OWNER OR CONTRIBUTORS BE
 * LIABLE FOR ANY DIRECT, INDIRECT, INCIDENTAL, SPECIAL, EXEMPLARY, OR
 * CONSEQUENTIAL DAMAGES (INCLUDING, BUT NOT LIMITED TO, PROCUREMENT OF
 * SUBSTITUTE GOODS OR SERVICES; LOSS OF USE, DATA, OR PROFITS; OR BUSINESS
 * INTERRUPTION) HOWEVER CAUSED AND ON ANY THEORY OF LIABILITY, WHETHER IN
 * CONTRACT, STRICT LIABILITY, OR TORT (INCLUDING NEGLIGENCE OR OTHERWISE)
 * ARISING IN ANY WAY OUT OF THE USE OF THIS SOFTWARE, EVEN IF ADVISED OF THE
 * POSSIBILITY OF SUCH DAMAGE.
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
import java.awt.geom.Path2D;

/**
 * A Swing component that renders two rotating and separating semicircles.
 *
 * <p>This is a migration of the {@code Halves} composable from the Aurora loading
 * module. This is a modified version of the original source code by Jakub Krehel
 * available under the MIT license.</p>
 *
 * @author Kirill Grouchnikov
 */
public class HalvesSpinner extends BaseSpinner {

    private static final int DEFAULT_DURATION = 3200;
    private static final TimelineEase EASING = new Spline(0.65f, 0f, 0.35f, 1f);
    private static final KeyFrames<Float> ROTATION_KEY_FRAMES = new KeyFrames<>(
            KeyValues.create(0f, 0f, 90f, 90f, 180f, 180f),
            new KeyTimes(0f, 0.22f, 0.42f, 0.72f, 0.92f, 1f), EASING);
    private static final KeyFrames<Float> SEPARATION_KEY_FRAMES = new KeyFrames<>(
            KeyValues.create(0f, 0f, 3.5f, 3.5f, 0f, 0f, 3.5f, 3.5f, 0f, 0f),
            new KeyTimes(0f, 0.04f, 0.18f, 0.24f, 0.42f, 0.54f, 0.68f, 0.74f, 0.92f, 1f),
            EASING);

    private float rotation;
    private float separation;
    private SwingRepaintTimeline rotationTimeline;
    private SwingRepaintTimeline separationTimeline;

    /** Creates a halves spinner with the default color and duration. */
    public HalvesSpinner() {
        this(Color.BLACK, DEFAULT_DURATION);
    }

    /**
     * Creates a halves spinner with the specified color and default duration.
     *
     * @param color the color of the spinner
     */
    public HalvesSpinner(Color color) {
        this(color, DEFAULT_DURATION);
    }

    /**
     * Creates a halves spinner with the specified color and duration.
     *
     * @param color the color of the spinner
     * @param duration the duration of one full animation cycle in milliseconds
     */
    public HalvesSpinner(Color color, int duration) {
        super(color, duration);
    }

    @Override
    protected void startAnimations() {
        if (this.rotationTimeline != null) return;

        this.rotationTimeline = SwingRepaintTimeline.repaintBuilder(this)
                .addPropertyToInterpolate(
                        Timeline.<Float>property("rotation")
                                .getWith((obj, fieldName) -> rotation)
                                .setWith((obj, fieldName, value) -> rotation = value)
                                .goingThrough(ROTATION_KEY_FRAMES))
                .setEase(new Linear())
                .setDuration(this.duration)
                .build();
        this.separationTimeline = SwingRepaintTimeline.repaintBuilder(this)
                .addPropertyToInterpolate(
                        Timeline.<Float>property("separation")
                                .getWith((obj, fieldName) -> separation)
                                .setWith((obj, fieldName, value) -> separation = value)
                                .goingThrough(SEPARATION_KEY_FRAMES))
                .setEase(new Linear())
                .setDuration(this.duration)
                .build();

        SwingRepaintTimeline rotationAnimation = this.rotationTimeline;
        SwingRepaintTimeline separationAnimation = this.separationTimeline;
        SwingUtilities.invokeLater(() -> {
            if (HalvesSpinner.this.isDisplayable() &&
                    HalvesSpinner.this.rotationTimeline == rotationAnimation &&
                    HalvesSpinner.this.separationTimeline == separationAnimation) {
                rotationAnimation.playLoop(RepeatBehavior.LOOP);
                separationAnimation.playLoop(RepeatBehavior.LOOP);
            }
        });
    }

    @Override
    protected void stopAnimations() {
        if (this.rotationTimeline != null) {
            this.rotationTimeline.abort();
            this.rotationTimeline = null;
        }
        if (this.separationTimeline != null) {
            this.separationTimeline.abort();
            this.separationTimeline = null;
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
                    float centerX = dx + dim / 2f;
                    float centerY = dy + dim / 2f;
                    float radius = 7f * scale;
                    float overlap = 0.4f * scale;
                    Graphics2D rotated = (Graphics2D) graphics1X.create();
                    rotated.rotate(Math.toRadians(rotation), centerX, centerY);
                    rotated.setColor(color);
                    for (int side : new int[]{-1, 1}) {
                        Path2D.Float half = new Path2D.Float();
                        half.moveTo(centerX - radius, centerY + side * overlap);
                        half.lineTo(centerX - radius, centerY);
                        half.curveTo(centerX - radius, centerY - side * radius * 0.5522848f,
                                centerX - radius * 0.5522848f, centerY - side * radius,
                                centerX, centerY - side * radius);
                        half.curveTo(centerX + radius * 0.5522848f, centerY - side * radius,
                                centerX + radius, centerY - side * radius * 0.5522848f,
                                centerX + radius, centerY);
                        half.lineTo(centerX + radius, centerY + side * overlap);
                        half.closePath();

                        Graphics2D separated = (Graphics2D) rotated.create();
                        separated.translate(-side * separation * scale, 0f);
                        separated.fill(half);
                        separated.dispose();
                    }
                    rotated.dispose();
                });

        graphics.dispose();
    }
}