// Created by Binamar, 2026-12: Dedicated VBFI (KiriKiri Z) touch controls layout generator
package com.winlator.inputcontrols;

import android.content.Context;

import com.winlator.core.FileUtils;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;

public abstract class VBFITouchProfileBuilder {
    public static final String PROFILE_NAME = "VBFI (KiriKiri Z)";

    public static ControlsProfile createOrGetProfile(Context context, InputControlsManager manager) {
        if (context == null || manager == null) return null;
        ArrayList<ControlsProfile> profiles = manager.getProfiles();
        for (ControlsProfile profile : profiles) {
            if (PROFILE_NAME.equals(profile.getName())) {
                return profile;
            }
        }

        ControlsProfile profile = manager.createProfile(PROFILE_NAME);
        if (profile == null) return null;

        try {
            JSONObject data = new JSONObject();
            data.put("id", profile.id);
            data.put("name", PROFILE_NAME);
            data.put("cursorSpeed", 1.0f);

            JSONArray elements = new JSONArray();
            elements.put(createButton(Binding.MOUSE_LEFT_BUTTON, ControlElement.Shape.CIRCLE, "CLICK", 0.91f, 0.78f, 1.15f, false));
            elements.put(createButton(Binding.MOUSE_RIGHT_BUTTON, ControlElement.Shape.ROUND_RECT, "MENU", 0.90f, 0.56f, 1.0f, false));
            elements.put(createButton(Binding.MOUSE_SCROLL_UP, ControlElement.Shape.ROUND_RECT, "LOG", 0.09f, 0.56f, 1.0f, false));
            elements.put(createButton(Binding.KEY_CTRL_L, ControlElement.Shape.ROUND_RECT, "SKIP", 0.09f, 0.78f, 1.05f, false));
            elements.put(createButton(Binding.KEY_A, ControlElement.Shape.ROUND_RECT, "AUTO", 0.09f, 0.36f, 0.95f, false));
            elements.put(createButton(Binding.KEY_F5, ControlElement.Shape.RECT, "Q.SAVE", 0.90f, 0.16f, 0.9f, false));
            elements.put(createButton(Binding.KEY_F9, ControlElement.Shape.RECT, "Q.LOAD", 0.90f, 0.31f, 0.9f, false));
            data.put("elements", elements);

            File file = ControlsProfile.getProfileFile(context, profile.id);
            FileUtils.writeString(file, data.toString());
            return profile;
        }
        catch (JSONException e) {
            return profile;
        }
    }

    private static JSONObject createButton(
            Binding binding,
            ControlElement.Shape shape,
            String text,
            float x,
            float y,
            float scale,
            boolean toggleSwitch
    ) throws JSONException {
        JSONObject element = new JSONObject();
        element.put("type", ControlElement.Type.BUTTON.name());
        element.put("shape", shape.name());

        JSONArray bindings = new JSONArray();
        bindings.put(binding.name());
        bindings.put(Binding.NONE.name());
        bindings.put(Binding.NONE.name());
        bindings.put(Binding.NONE.name());
        element.put("bindings", bindings);

        element.put("scale", Float.valueOf(scale));
        element.put("x", Float.valueOf(x));
        element.put("y", Float.valueOf(y));
        element.put("toggleSwitch", toggleSwitch);
        element.put("text", text);
        element.put("iconId", 0);
        return element;
    }
}
