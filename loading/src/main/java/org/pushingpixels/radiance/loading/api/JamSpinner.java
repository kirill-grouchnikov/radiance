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
 * IMPLIED WARRANTIES OF MERCHANTABILITY AND FITNESS FOR A PARTICULAR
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
import org.pushingpixels.radiance.animation.api.interpolator.KeyFrames;
import org.pushingpixels.radiance.animation.api.interpolator.KeyTimes;
import org.pushingpixels.radiance.animation.api.interpolator.KeyValues;
import org.pushingpixels.radiance.animation.api.swing.SwingRepaintTimeline;
import org.pushingpixels.radiance.common.api.RadianceCommonCortex;

import javax.swing.*;
import java.awt.*;
import java.awt.geom.Ellipse2D;

/**
 * A Swing component that renders six dots moving along a rotating orbit.
 *
 * <p>This is a migration of the {@code Jam} composable from the Aurora loading
 * module. This is a modified version of the original source code by Jakub Krehel
 * available under the MIT license.</p>
 *
 * @author Kirill Grouchnikov
 */
public class JamSpinner extends BaseSpinner {

    private static final int DEFAULT_DURATION = 4000;
    private static final float TWO_PI = (float) (2.0 * Math.PI);
    private static final KeyFrames<Float> CAR_KEY_FRAMES = new KeyFrames<>(
            KeyValues.create(0f, 1f), new KeyTimes(0f, 1f));

    private final float[] carProgresses = new float[6];
    private float roadAngle;
    private SwingRepaintTimeline roadTimeline;
    private SwingRepaintTimeline[] carTimelines;

    /** Creates a jam spinner with the default color and duration. */
    public JamSpinner() {
        this(Color.BLACK, DEFAULT_DURATION);
    }

    /**
     * Creates a jam spinner with the specified color and default duration.
     *
     * @param color the color of the spinner
     */
    public JamSpinner(Color color) {
        this(color, DEFAULT_DURATION);
    }

    /**
     * Creates a jam spinner with the specified color and duration.
     *
     * @param color the color of the spinner
     * @param duration the duration of one full animation cycle in milliseconds
     */
    public JamSpinner(Color color, int duration) {
        super(color, duration);
    }

    @Override
    protected void startAnimations() {
        if (this.roadTimeline != null) return;

        this.roadTimeline = SwingRepaintTimeline.repaintBuilder(this)
                .addPropertyToInterpolate(
                        Timeline.<Float>property("roadAngle")
                                .getWith((obj, fieldName) -> roadAngle)
                                .setWith((obj, fieldName, value) -> roadAngle = value)
                                .from(0f).to(-360f))
                .setEase(new Linear())
                .setDuration(this.duration)
                .build();

        this.carTimelines = new SwingRepaintTimeline[this.carProgresses.length];
        for (int index = 0; index < this.carTimelines.length; index++) {
            final int carIndex = index;
            this.carTimelines[index] = SwingRepaintTimeline.repaintBuilder(this)
                    .addPropertyToInterpolate(
                            Timeline.<Float>property("carProgress" + index)
                                    .getWith((obj, fieldName) -> carProgresses[carIndex])
                                    .setWith((obj, fieldName, value) ->
                                            carProgresses[carIndex] = value)
                                    .goingThrough(CAR_KEY_FRAMES))
                    .setEase(new Linear())
                    .setDuration(this.duration / 2)
                    .build();
        }

        SwingRepaintTimeline roadAnimation = this.roadTimeline;
        SwingRepaintTimeline[] animations = this.carTimelines;
        SwingUtilities.invokeLater(() -> {
            if (JamSpinner.this.isDisplayable() &&
                    JamSpinner.this.roadTimeline == roadAnimation &&
                    JamSpinner.this.carTimelines == animations) {
                roadAnimation.playLoop(RepeatBehavior.LOOP);
                for (int index = 0; index < animations.length; index++) {
                    animations[index].playLoopSkipping(RepeatBehavior.LOOP,
                            index * JamSpinner.this.duration / 12);
                }
            }
        });
    }

    @Override
    protected void stopAnimations() {
        if (this.roadTimeline != null) {
            this.roadTimeline.abort();
            this.roadTimeline = null;
        }
        if (this.carTimelines != null) {
            for (SwingRepaintTimeline timeline : this.carTimelines) {
                timeline.abort();
            }
            this.carTimelines = null;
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
                    float orbitRadius = 8.5f * scale;
                    Graphics2D rotated = (Graphics2D) graphics1X.create();
                    rotated.rotate(Math.toRadians(roadAngle), centerX, centerY);
                    rotated.setColor(color);
                    for (int index = 0; index < carProgresses.length; index++) {
                        float carProgress = carProgresses[index];
                        carProgress -= (float) Math.floor(carProgress);
                        float angle = TWO_PI * carProgress +
                                0.5f * (float) Math.sin(TWO_PI * carProgress);
                        float dotCenterX = centerX + orbitRadius *
                                (float) Math.cos(-Math.PI / 2.0 + angle);
                        float dotCenterY = centerY + orbitRadius *
                                (float) Math.sin(-Math.PI / 2.0 + angle);
                        float radius = 1.85f * scale;
                        rotated.fill(new Ellipse2D.Float(dotCenterX - radius,
                                dotCenterY - radius,
                                radius * 2f, radius * 2f));
                    }
                    rotated.dispose();
                });

        graphics.dispose();
    }
}