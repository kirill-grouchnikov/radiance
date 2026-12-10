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
import java.awt.geom.Ellipse2D;

/**
 * A Swing component that renders six dots folding in alternating pairs.
 *
 * <p>This is a migration of the {@code Hexad} composable from the Aurora loading
 * module. This is a modified version of the original source code by Jakub Krehel
 * available under the MIT license.</p>
 *
 * @author Kirill Grouchnikov
 */
public class HexadSpinner extends BaseSpinner {

    private static final int DEFAULT_DURATION = 2400;
    private static final TimelineEase EASING = new Spline(0.65f, 0f, 0.35f, 1f);
    private static final KeyFrames<Float> FOLD_KEY_FRAMES = new KeyFrames<>(
            KeyValues.create(0f, 0f, 4.5f, 4.5f, 0f, 0f),
            new KeyTimes(0f, 0.08f, 0.22f, 0.36f, 0.5f, 1f), EASING);

    private final float[] folds = {0f, 0f};
    private SwingRepaintTimeline[] foldTimelines;

    /** Creates a hexad spinner with the default color and duration. */
    public HexadSpinner() {
        this(Color.BLACK, DEFAULT_DURATION);
    }

    /**
     * Creates a hexad spinner with the specified color and default duration.
     *
     * @param color the color of the spinner
     */
    public HexadSpinner(Color color) {
        this(color, DEFAULT_DURATION);
    }

    /**
     * Creates a hexad spinner with the specified color and duration.
     *
     * @param color the color of the spinner
     * @param duration the duration of one full animation cycle in milliseconds
     */
    public HexadSpinner(Color color, int duration) {
        super(color, duration);
    }

    @Override
    protected void startAnimations() {
        if (this.foldTimelines != null) return;

        this.foldTimelines = new SwingRepaintTimeline[this.folds.length];
        for (int index = 0; index < this.foldTimelines.length; index++) {
            final int foldIndex = index;
            this.foldTimelines[index] = SwingRepaintTimeline.repaintBuilder(this)
                    .addPropertyToInterpolate(
                            Timeline.<Float>property("fold" + index)
                                    .getWith((obj, fieldName) -> folds[foldIndex])
                                    .setWith((obj, fieldName, value) -> folds[foldIndex] = value)
                                    .goingThrough(FOLD_KEY_FRAMES))
                    .setEase(new Linear())
                    .setDuration(this.duration)
                    .setInitialDelay(index * this.duration / 2)
                    .build();
        }

        SwingRepaintTimeline[] animations = this.foldTimelines;
        SwingUtilities.invokeLater(() -> {
            if (HexadSpinner.this.isDisplayable() && HexadSpinner.this.foldTimelines == animations) {
                for (SwingRepaintTimeline timeline : animations) {
                    timeline.playLoop(RepeatBehavior.LOOP);
                }
            }
        });
    }

    @Override
    protected void stopAnimations() {
        if (this.foldTimelines != null) {
            for (SwingRepaintTimeline timeline : this.foldTimelines) {
                timeline.abort();
            }
            this.foldTimelines = null;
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
                    graphics1X.setColor(color);
                    for (int dot = 0; dot < 6; dot++) {
                        Graphics2D rotated = (Graphics2D) graphics1X.create();
                        rotated.rotate(Math.toRadians(dot * 60f), centerX, centerY);
                        float fold = folds[dot % 2];
                        float radius = 2f * scale;
                        float dotCenterY = centerY - 9f * scale + fold * scale;
                        rotated.fill(new Ellipse2D.Float(
                                centerX - radius, dotCenterY - radius, radius * 2f, radius * 2f));
                        rotated.dispose();
                    }
                });

        graphics.dispose();
    }
}