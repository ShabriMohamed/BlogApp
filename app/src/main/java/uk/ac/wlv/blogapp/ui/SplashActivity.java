package uk.ac.wlv.blogapp.ui;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.BounceInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import uk.ac.wlv.blogapp.R;
import uk.ac.wlv.blogapp.utils.SessionManager;

public class SplashActivity extends AppCompatActivity {

    private static final int SPLASH_DURATION = 3000; // 3 seconds
    private static final int ANIMATION_DURATION = 2500;

    private ImageView ivLogo;
    private TextView tvAppName;
    private TextView tvTagline;
    private View backgroundGradient;
    private View particleContainer;

    private SessionManager sessionManager;
    private Handler handler;
    private Runnable navigationRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Hide status bar for immersive experience
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_LAYOUT_STABLE
                        | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                        | View.SYSTEM_UI_FLAG_FULLSCREEN
                        | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
        );

        setContentView(R.layout.activity_splash);

        sessionManager = new SessionManager(this);
        handler = new Handler(Looper.getMainLooper());

        initializeViews();
        setupInitialState();
        startAnimations();
        scheduleNavigation();
    }

    private void initializeViews() {
        ivLogo = findViewById(R.id.ivLogo);
        tvAppName = findViewById(R.id.tvAppName);
        tvTagline = findViewById(R.id.tvTagline);
        backgroundGradient = findViewById(R.id.backgroundGradient);
        particleContainer = findViewById(R.id.particleContainer);
    }

    private void setupInitialState() {
        // Set initial states for animations
        ivLogo.setScaleX(0f);
        ivLogo.setScaleY(0f);
        ivLogo.setAlpha(0f);
        ivLogo.setRotation(-180f);

        tvAppName.setAlpha(0f);
        tvAppName.setTranslationY(100f);

        tvTagline.setAlpha(0f);
        tvTagline.setTranslationY(50f);

        backgroundGradient.setAlpha(0f);
    }

    private void startAnimations() {
        AnimatorSet masterAnimator = new AnimatorSet();

        // Background fade in
        ObjectAnimator backgroundFade = ObjectAnimator.ofFloat(backgroundGradient, "alpha", 0f, 1f);
        backgroundFade.setDuration(800);
        backgroundFade.setInterpolator(new AccelerateDecelerateInterpolator());

        // Logo animations
        AnimatorSet logoAnimatorSet = createLogoAnimations();

        // Text animations
        AnimatorSet textAnimatorSet = createTextAnimations();

        // Particle effects
        startParticleAnimations();

        // Combine all animations
        masterAnimator.playSequentially(
                backgroundFade,
                logoAnimatorSet,
                textAnimatorSet
        );

        masterAnimator.start();

        // Add breathing effect to logo
        startLogoBreathingEffect();
    }

    private AnimatorSet createLogoAnimations() {
        AnimatorSet logoSet = new AnimatorSet();

        // Scale and fade in
        ObjectAnimator scaleX = ObjectAnimator.ofFloat(ivLogo, "scaleX", 0f, 1.2f, 1f);
        ObjectAnimator scaleY = ObjectAnimator.ofFloat(ivLogo, "scaleY", 0f, 1.2f, 1f);
        ObjectAnimator alpha = ObjectAnimator.ofFloat(ivLogo, "alpha", 0f, 1f);
        ObjectAnimator rotation = ObjectAnimator.ofFloat(ivLogo, "rotation", -180f, 0f);

        scaleX.setDuration(1000);
        scaleY.setDuration(1000);
        alpha.setDuration(800);
        rotation.setDuration(1000);

        scaleX.setInterpolator(new OvershootInterpolator(1.5f));
        scaleY.setInterpolator(new OvershootInterpolator(1.5f));
        alpha.setInterpolator(new AccelerateDecelerateInterpolator());
        rotation.setInterpolator(new AccelerateDecelerateInterpolator());

        logoSet.playTogether(scaleX, scaleY, alpha, rotation);
        logoSet.setStartDelay(300);

        return logoSet;
    }

    private AnimatorSet createTextAnimations() {
        AnimatorSet textSet = new AnimatorSet();

        // App name animation
        ObjectAnimator appNameAlpha = ObjectAnimator.ofFloat(tvAppName, "alpha", 0f, 1f);
        ObjectAnimator appNameTranslation = ObjectAnimator.ofFloat(tvAppName, "translationY", 100f, 0f);

        appNameAlpha.setDuration(600);
        appNameTranslation.setDuration(600);
        appNameAlpha.setInterpolator(new AccelerateDecelerateInterpolator());
        appNameTranslation.setInterpolator(new OvershootInterpolator(1.2f));

        AnimatorSet appNameSet = new AnimatorSet();
        appNameSet.playTogether(appNameAlpha, appNameTranslation);

        // Tagline animation
        ObjectAnimator taglineAlpha = ObjectAnimator.ofFloat(tvTagline, "alpha", 0f, 1f);
        ObjectAnimator taglineTranslation = ObjectAnimator.ofFloat(tvTagline, "translationY", 50f, 0f);

        taglineAlpha.setDuration(500);
        taglineTranslation.setDuration(500);
        taglineAlpha.setInterpolator(new AccelerateDecelerateInterpolator());
        taglineTranslation.setInterpolator(new OvershootInterpolator(1.1f));

        AnimatorSet taglineSet = new AnimatorSet();
        taglineSet.playTogether(taglineAlpha, taglineTranslation);
        taglineSet.setStartDelay(200);

        textSet.playSequentially(appNameSet, taglineSet);
        textSet.setStartDelay(800);

        return textSet;
    }

    private void startLogoBreathingEffect() {
        ObjectAnimator breathe = ObjectAnimator.ofFloat(ivLogo, "scaleX", 1f, 1.05f, 1f);
        ObjectAnimator breatheY = ObjectAnimator.ofFloat(ivLogo, "scaleY", 1f, 1.05f, 1f);

        breathe.setDuration(2000);
        breatheY.setDuration(2000);
        breathe.setRepeatCount(ValueAnimator.INFINITE);
        breatheY.setRepeatCount(ValueAnimator.INFINITE);
        breathe.setInterpolator(new AccelerateDecelerateInterpolator());
        breatheY.setInterpolator(new AccelerateDecelerateInterpolator());

        AnimatorSet breathingSet = new AnimatorSet();
        breathingSet.playTogether(breathe, breatheY);
        breathingSet.setStartDelay(1500);
        breathingSet.start();
    }

    private void startParticleAnimations() {
        for (int i = 0; i < 6; i++) {
            createFloatingParticle(i * 300);
        }
    }

    private void createFloatingParticle(int delay) {
        View particle = new View(this);
        particle.setBackgroundResource(R.drawable.particle_circle);

        int size = (int) (Math.random() * 20 + 10);
        ViewGroup.LayoutParams params = new ViewGroup.LayoutParams(size, size);
        particle.setLayoutParams(params);
        particle.setAlpha(0.3f);

        if (particleContainer instanceof ViewGroup) {
            ((ViewGroup) particleContainer).addView(particle);
        }

        // Random position
        float startX = (float) (Math.random() * getResources().getDisplayMetrics().widthPixels);
        float startY = getResources().getDisplayMetrics().heightPixels + 100;
        float endY = -100f;

        particle.setX(startX);
        particle.setY(startY);

        ObjectAnimator moveY = ObjectAnimator.ofFloat(particle, "translationY", 0f, endY - startY);
        ObjectAnimator moveX = ObjectAnimator.ofFloat(particle, "translationX", 0f, (float) ((Math.random() - 0.5) * 200));
        ObjectAnimator fade = ObjectAnimator.ofFloat(particle, "alpha", 0.3f, 0f);

        moveY.setDuration(4000 + (int) (Math.random() * 2000));
        moveX.setDuration(4000 + (int) (Math.random() * 2000));
        fade.setDuration(4000 + (int) (Math.random() * 2000));


        moveY.setRepeatCount(ValueAnimator.INFINITE);
        moveX.setRepeatCount(ValueAnimator.INFINITE);
        fade.setRepeatCount(ValueAnimator.INFINITE);

        moveY.setInterpolator(new AccelerateDecelerateInterpolator());
        moveX.setInterpolator(new AccelerateDecelerateInterpolator());


        AnimatorSet particleSet = new AnimatorSet();
        particleSet.playTogether(moveY, moveX, fade);
        particleSet.setStartDelay(delay);
        particleSet.start();
    }

    private void scheduleNavigation() {
        navigationRunnable = () -> {
            // Exit animation
            ObjectAnimator logoFadeOut = ObjectAnimator.ofFloat(ivLogo, "alpha", 1f, 0f);
            ObjectAnimator textFadeOut = ObjectAnimator.ofFloat(tvAppName, "alpha", 1f, 0f);
            ObjectAnimator taglineFadeOut = ObjectAnimator.ofFloat(tvTagline, "alpha", 1f, 0f);

            logoFadeOut.setDuration(300);
            textFadeOut.setDuration(300);
            taglineFadeOut.setDuration(300);

            AnimatorSet exitSet = new AnimatorSet();
            exitSet.playTogether(logoFadeOut, textFadeOut, taglineFadeOut);
            exitSet.addListener(new AnimatorListenerAdapter() {
                @Override
                public void onAnimationEnd(Animator animation) {
                    navigateToNextScreen();
                }
            });
            exitSet.start();
        };

        handler.postDelayed(navigationRunnable, SPLASH_DURATION);
    }

    private void navigateToNextScreen() {
        Intent intent;
        if (sessionManager.isLoggedIn() && sessionManager.getUser() != null) {
            intent = new Intent(SplashActivity.this, MainActivity.class);
        } else {
            intent = new Intent(SplashActivity.this, LoginActivity.class);
        }

        startActivity(intent);
        overridePendingTransition(android.R.anim.fade_in, android.R.anim.fade_out);
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (handler != null && navigationRunnable != null) {
            handler.removeCallbacks(navigationRunnable);
        }
    }

    @Override
    public void onBackPressed() {
        // Disable back button during splash
    }
}
