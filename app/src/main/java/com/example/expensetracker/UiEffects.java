package com.example.expensetracker;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.DecelerateInterpolator;

public final class UiEffects {

    private UiEffects() {
    }

    public static void animateEntrance(View view, long delayMs, float distanceDp) {
        float distancePx = dp(view, distanceDp);
        view.setAlpha(0f);
        view.setTranslationY(distancePx);
        view.animate()
                .alpha(1f)
                .translationY(0f)
                .setStartDelay(delayMs)
                .setDuration(520L)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }

    public static void pulse(View view) {
        view.animate().cancel();
        view.animate()
                .scaleX(1.03f)
                .scaleY(1.03f)
                .setDuration(150L)
                .withEndAction(() -> view.animate()
                        .scaleX(1f)
                        .scaleY(1f)
                        .setDuration(180L)
                        .setInterpolator(new DecelerateInterpolator())
                        .start())
                .start();
    }

    public static void startFloating(View view, long durationMs, float xShiftDp, float yShiftDp) {
        float xShiftPx = dp(view, xShiftDp);
        float yShiftPx = dp(view, yShiftDp);

        ObjectAnimator moveX = ObjectAnimator.ofFloat(
                view, View.TRANSLATION_X, 0f, xShiftPx, -xShiftPx, 0f);
        ObjectAnimator moveY = ObjectAnimator.ofFloat(
                view, View.TRANSLATION_Y, 0f, -yShiftPx, yShiftPx, 0f);
        ObjectAnimator scaleX = ObjectAnimator.ofFloat(view, View.SCALE_X, 1f, 1.08f, 0.96f, 1f);
        ObjectAnimator scaleY = ObjectAnimator.ofFloat(view, View.SCALE_Y, 1f, 1.08f, 0.96f, 1f);
        ObjectAnimator alpha = ObjectAnimator.ofFloat(view, View.ALPHA, 0.18f, 0.33f, 0.2f);

        moveX.setRepeatCount(ValueAnimator.INFINITE);
        moveY.setRepeatCount(ValueAnimator.INFINITE);
        scaleX.setRepeatCount(ValueAnimator.INFINITE);
        scaleY.setRepeatCount(ValueAnimator.INFINITE);
        alpha.setRepeatCount(ValueAnimator.INFINITE);

        moveX.setDuration(durationMs);
        moveY.setDuration(durationMs + 800L);
        scaleX.setDuration(durationMs + 500L);
        scaleY.setDuration(durationMs + 500L);
        alpha.setDuration(durationMs + 300L);

        AnimatorSet set = new AnimatorSet();
        set.playTogether(moveX, moveY, scaleX, scaleY, alpha);
        set.setInterpolator(new AccelerateDecelerateInterpolator());
        set.start();
    }

    private static float dp(View view, float value) {
        return value * view.getResources().getDisplayMetrics().density;
    }
}
