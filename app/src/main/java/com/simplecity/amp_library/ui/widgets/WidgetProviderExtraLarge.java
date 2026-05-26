package com.simplecity.amp_library.ui.widgets;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Resources;
import android.support.annotation.Nullable;
import android.os.Environment;
import android.support.v4.content.ContextCompat;
import android.view.View;
import android.widget.RemoteViews;
import com.simplecity.amp_library.R;
import com.simplecity.amp_library.model.Song;
import com.simplecity.amp_library.playback.MusicService;
import com.simplecity.amp_library.utils.ColorUtils;
import com.simplecity.amp_library.utils.DrawableUtils;
import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class WidgetProviderExtraLarge extends BaseWidgetProvider {

    private static final String TAG = "MusicAppWidgetProvider";

    public static final String ARG_EXTRA_LARGE_LAYOUT_ID = "widget_extra_large_layout_id_";

    public static final String CMDAPPWIDGETUPDATE = "appwidgetupdate_extra_large";

    @Inject
    public WidgetProviderExtraLarge() {
    }

    @Override
    public String getUpdateCommandString() {
        return CMDAPPWIDGETUPDATE;
    }

    @Override
    public String getLayoutIdString() {
        return ARG_EXTRA_LARGE_LAYOUT_ID;
    }

    @Override
    public int getWidgetLayoutId() {
        return R.layout.widget_layout_extra_large;
    }

    @Override
    public int getRootViewId() {
        return R.id.widget_layout_extra_large;
    }

    @Override
    protected void initialiseWidget(Context context, SharedPreferences sharedPreferences, int appWidgetId) {
        final Resources res = context.getResources();
        final RemoteViews views = new RemoteViews(context.getPackageName(), mLayoutId);

        views.setViewVisibility(R.id.text1, View.GONE);
        views.setTextViewText(R.id.text2, res.getText(R.string.widget_initial_text));

        int textColor = sharedPreferences.getInt(ARG_WIDGET_TEXT_COLOR + appWidgetId, ContextCompat.getColor(context, R.color.white));
        views.setImageViewResource(R.id.next_button, R.drawable.ic_skip_next_24dp);
        views.setImageViewResource(R.id.prev_button, R.drawable.ic_skip_previous_24dp);
        views.setTextColor(R.id.text2, textColor);
        views.setTextColor(R.id.text1, textColor);

        int backgroundColor = sharedPreferences.getInt(ARG_WIDGET_BACKGROUND_COLOR + appWidgetId, ColorUtils.adjustAlpha(ContextCompat.getColor(context, R.color.white), 35 / 255f));
        views.setInt(R.id.widget_layout_extra_large, "setBackgroundColor", backgroundColor);
        int colorFilter = sharedPreferences.getInt(ARG_WIDGET_COLOR_FILTER + appWidgetId, -1);
        if (colorFilter != -1) {
            views.setInt(R.id.album_art, "setColorFilter", colorFilter);
        }
        boolean showAlbumArt = sharedPreferences.getBoolean(ARG_WIDGET_SHOW_ARTWORK + appWidgetId, true);
        if (!showAlbumArt) {
            views.setViewVisibility(R.id.album_art, View.GONE);
        }

        setupButtons(context, views, appWidgetId, getRootViewId());
        pushUpdate(context, appWidgetId, views);
    }

    @Override
    public void update(MusicService service, SharedPreferences sharedPreferences, int[] appWidgetIds, boolean updateArtwork) {

        if (appWidgetIds == null) {
            return;
        }

        for (int appWidgetId : appWidgetIds) {

            boolean showAlbumArt = sharedPreferences.getBoolean(ARG_WIDGET_SHOW_ARTWORK + appWidgetId, true);

            mLayoutId = sharedPreferences.getInt(ARG_EXTRA_LARGE_LAYOUT_ID + appWidgetId, R.layout.widget_layout_extra_large);

            final Resources res = service.getResources();
            final RemoteViews views = new RemoteViews(service.getPackageName(), mLayoutId);

            Song song = service.getSong();
            CharSequence errorState = resolveErrorState(res, song);
            applyTitleViews(views, song, errorState);

            boolean invertIcons = sharedPreferences.getBoolean(ARG_WIDGET_INVERT_ICONS + appWidgetId, false);
            applyPlayPauseButton(service, views, invertIcons, service.isPlaying());
            setupShuffleView(service, views, invertIcons);
            setupRepeatView(service, views, invertIcons);
            applyTransportButtons(service, views, invertIcons, sharedPreferences, appWidgetId);
            applyWidgetColors(service, views, sharedPreferences, appWidgetId);

            setupButtons(service, views, appWidgetId, getRootViewId());

            if (!showAlbumArt) {
                views.setViewVisibility(R.id.album_art, View.GONE);
            }

            pushUpdate(service, appWidgetId, views);

            if (updateArtwork && errorState == null && showAlbumArt) {

                views.setImageViewResource(R.id.album_art, R.drawable.ic_placeholder_light_large);

                doOnMainThread(() -> loadArtwork(service, appWidgetIds, views, 1024));
            }
        }
    }

    @Nullable
    private CharSequence resolveErrorState(Resources res, @Nullable Song song) {
        String status = Environment.getExternalStorageState();
        if (status.equals(Environment.MEDIA_SHARED) || status.equals(Environment.MEDIA_UNMOUNTED)) {
            return res.getText(android.os.Environment.isExternalStorageRemovable()
                    ? R.string.sdcard_busy_title
                    : R.string.sdcard_busy_title_nosdcard);
        }
        if (status.equals(Environment.MEDIA_REMOVED)) {
            return res.getText(android.os.Environment.isExternalStorageRemovable()
                    ? R.string.sdcard_missing_title
                    : R.string.sdcard_missing_title_nosdcard);
        }
        if (song == null) {
            return res.getText(R.string.emptyplaylist);
        }
        return null;
    }

    private void applyTitleViews(RemoteViews views, @Nullable Song song, @Nullable CharSequence errorState) {
        if (errorState != null) {
            views.setViewVisibility(R.id.text1, View.GONE);
            views.setTextViewText(R.id.text2, errorState);
            return;
        }
        views.setViewVisibility(R.id.text1, View.VISIBLE);
        views.setTextViewText(R.id.text1, song.name);
        views.setTextViewText(R.id.text2, song.albumArtistName + " • " + song.albumName);
    }

    private void applyPlayPauseButton(MusicService service, RemoteViews views, boolean invertIcons, boolean isPlaying) {
        int drawable = isPlaying ? R.drawable.ic_pause_24dp : R.drawable.ic_play_24dp;
        if (invertIcons) {
            views.setImageViewBitmap(R.id.play_button, DrawableUtils.getBlackBitmap(service, drawable));
        } else {
            views.setImageViewResource(R.id.play_button, drawable);
        }
    }

    private void applyTransportButtons(MusicService service, RemoteViews views, boolean invertIcons, SharedPreferences sharedPreferences, int appWidgetId) {
        if (invertIcons) {
            views.setImageViewBitmap(R.id.next_button, DrawableUtils.getBlackBitmap(service, R.drawable.ic_skip_next_24dp));
            views.setImageViewBitmap(R.id.prev_button, DrawableUtils.getBlackBitmap(service, R.drawable.ic_skip_previous_24dp));
        } else {
            views.setImageViewResource(R.id.next_button, R.drawable.ic_skip_next_24dp);
            views.setImageViewResource(R.id.prev_button, R.drawable.ic_skip_previous_24dp);
        }
        int textColor = sharedPreferences.getInt(ARG_WIDGET_TEXT_COLOR + appWidgetId, ContextCompat.getColor(service, R.color.white));
        views.setTextColor(R.id.text2, textColor);
        views.setTextColor(R.id.text1, textColor);
    }

    private void applyWidgetColors(MusicService service, RemoteViews views, SharedPreferences sharedPreferences, int appWidgetId) {
        int backgroundColor = sharedPreferences.getInt(ARG_WIDGET_BACKGROUND_COLOR + appWidgetId, ColorUtils.adjustAlpha(ContextCompat.getColor(service, R.color.white), 35 / 255f));
        views.setInt(R.id.widget_layout_extra_large, "setBackgroundColor", backgroundColor);
    }
}