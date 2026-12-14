// Modified by Binamar, 2026-12: add per-shortcut Global Mode override and Game Profile (.json) preset/import/export
package com.winlator.contentdialog;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.os.Environment;
import android.view.Menu;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.PopupMenu;
import android.widget.Spinner;

import com.winlator.ContainerDetailFragment;
import com.winlator.MainActivity;
import com.winlator.R;
import com.winlator.ShortcutsFragment;
import com.winlator.box64.Box64PresetManager;
import com.winlator.container.DXWrapperPicker;
import com.winlator.container.GameProfileManager;
import com.winlator.container.GraphicsDriverPicker;
import com.winlator.container.GraphicsDrivers;
import com.winlator.container.PerformanceModeHelper;
import com.winlator.container.Shortcut;
import com.winlator.core.AppUtils;
import com.winlator.core.EnvVars;
import com.winlator.core.FileUtils;
import com.winlator.core.StringUtils;
import com.winlator.core.WineUtils;
import com.winlator.inputcontrols.ControlsProfile;
import com.winlator.inputcontrols.InputControlsManager;
import com.winlator.widget.EnvVarsView;
import com.winlator.win32.MSLink;
import com.winlator.win32.PEParser;
import com.winlator.winhandler.GamepadHandler;

import org.json.JSONException;
import org.json.JSONObject;

import java.io.File;
import java.util.ArrayList;

public class ShortcutSettingsDialog extends ContentDialog {
    private final ShortcutsFragment fragment;
    private final Shortcut shortcut;
    private InputControlsManager inputControlsManager;

    public ShortcutSettingsDialog(ShortcutsFragment fragment, Shortcut shortcut) {
        super(fragment.getContext(), R.layout.shortcut_settings_dialog);
        this.fragment = fragment;
        this.shortcut = shortcut;
        setTitle(shortcut.name);
        setIcon(R.drawable.icon_settings);

        createContentView();
    }

    private void createContentView() {
        final Context context = fragment.getContext();
        inputControlsManager = new InputControlsManager(context);
        LinearLayout llContent = findViewById(R.id.LLContent);
        llContent.getLayoutParams().width = AppUtils.getPreferredDialogWidth(context);

        final EditText etName = findViewById(R.id.ETName);
        etName.setText(shortcut.name);

        final EditText etExecArgs = findViewById(R.id.ETExecArgs);
        etExecArgs.setText(shortcut.getExtra("execArgs"));

        ContainerDetailFragment.loadScreenSizeSpinner(getContentView(), shortcut.getExtra("screenSize", shortcut.container.getScreenSize()));

        final LinearLayout llGraphicsDriver = findViewById(R.id.LLGraphicsDriver);
        final LinearLayout llDXWrapper = findViewById(R.id.LLDXWrapper);
        final String oldGraphicsDriverConfig = shortcut.getExtra("graphicsDriverConfig", shortcut.container.getGraphicsDriverConfig());
        String selectedGraphicsDriver = shortcut.getExtra("graphicsDriver", shortcut.container.getGraphicsDriver());
        final GraphicsDriverPicker[] graphicsDriverPickerRef = {
                new GraphicsDriverPicker(llGraphicsDriver, selectedGraphicsDriver, oldGraphicsDriverConfig)
        };

        String oldDXWrapperConfig = shortcut.getExtra("dxwrapperConfig", shortcut.container.getDXWrapperConfig());
        String selectedDXWrapper = shortcut.getExtra("dxwrapper", shortcut.container.getDXWrapper());
        final DXWrapperPicker[] dxwrapperPickerRef = {
                new DXWrapperPicker(llDXWrapper, graphicsDriverPickerRef[0], selectedDXWrapper, oldDXWrapperConfig)
        };

        findViewById(R.id.BTHelpDXWrapper).setOnClickListener((v) -> AppUtils.showHelpBox(context, v, R.string.dxwrapper_help_content));

        final Spinner sAudioDriver = findViewById(R.id.SAudioDriver);
        AppUtils.setSpinnerSelectionFromIdentifier(sAudioDriver, shortcut.getExtra("audioDriver", shortcut.container.getAudioDriver()));

        final View vAudioDriverConfig = findViewById(R.id.BTAudioDriverConfig);
        vAudioDriverConfig.setTag(shortcut.getExtra("audioDriverConfig", shortcut.container.getAudioDriverConfig()));
        vAudioDriverConfig.setOnClickListener((v) -> (new AudioDriverConfigDialog(v)).show());

        final CheckBox cbForceFullscreen = findViewById(R.id.CBForceFullscreen);
        cbForceFullscreen.setChecked(shortcut.getExtra("forceFullscreen", "0").equals("1"));

        final Spinner sBox64Preset = findViewById(R.id.SBox64Preset);
        Box64PresetManager.loadSpinner(sBox64Preset, shortcut.getExtra("box64Preset", shortcut.container.getBox64Preset()));

        final Spinner sPerformanceMode = findViewById(R.id.SPerformanceMode);
        final String initialMode = PerformanceModeHelper.normalize(shortcut.getExtra("performanceMode", shortcut.container.getPerformanceMode()));
        sPerformanceMode.setSelection(PerformanceModeHelper.toSpinnerIndex(initialMode), false);
        sPerformanceMode.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            private boolean initialized = false;

            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (!initialized) {
                    initialized = true;
                    return;
                }
                String mode = PerformanceModeHelper.fromSpinnerIndex(position);
                if (!PerformanceModeHelper.MODE_DEFAULT.equals(mode)) {
                    Box64PresetManager.loadSpinner(sBox64Preset, PerformanceModeHelper.resolveBox64Preset(mode, Box64PresetManager.getSpinnerSelectedId(sBox64Preset)));
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        final Spinner sControlsProfile = findViewById(R.id.SControlsProfile);
        loadControlsProfileSpinner(sControlsProfile, shortcut.getExtra("controlsProfile", "0"));

        final Spinner sDInputMapperType = findViewById(R.id.SDInputMapperType);
        sDInputMapperType.setSelection(Byte.parseByte(shortcut.getExtra("dinputMapperType", String.valueOf(GamepadHandler.DINPUT_MAPPER_TYPE_XINPUT))));

        ContainerDetailFragment.createWinComponentsTab(getContentView(), shortcut.getExtra("wincomponents", shortcut.container.getWinComponents()));
        final EnvVarsView envVarsView = createEnvVarsTab();

        AppUtils.setupTabLayout(getContentView(), R.id.TabLayout, R.id.LLTabWinComponents, R.id.LLTabEnvVars, R.id.LLTabAdvanced);

        final ProfileApplier applyProfile = (profileData) -> {
            if (profileData == null) return;
            try {
                if (profileData.has("performanceMode")) {
                    String mode = PerformanceModeHelper.normalize(profileData.getString("performanceMode"));
                    sPerformanceMode.setSelection(PerformanceModeHelper.toSpinnerIndex(mode), false);
                }

                if (profileData.has("screenSize")) {
                    ContainerDetailFragment.loadScreenSizeSpinner(getContentView(), profileData.getString("screenSize"));
                }

                if (profileData.has("graphicsDriver") || profileData.has("graphicsDriverConfig")
                        || profileData.has("dxwrapper") || profileData.has("dxwrapperConfig")) {
                    String nextGraphicsDriver = profileData.optString("graphicsDriver", graphicsDriverPickerRef[0].getGraphicsDriver());
                    String nextGraphicsConfig = profileData.optString("graphicsDriverConfig", graphicsDriverPickerRef[0].getGraphicsDriverConfig());
                    String nextDXWrapper = profileData.optString("dxwrapper", dxwrapperPickerRef[0].getDXWrapper());
                    String nextDXWrapperConfig = profileData.optString("dxwrapperConfig", dxwrapperPickerRef[0].getDXWrapperConfig());

                    graphicsDriverPickerRef[0] = new GraphicsDriverPicker(llGraphicsDriver, nextGraphicsDriver, nextGraphicsConfig);
                    dxwrapperPickerRef[0] = new DXWrapperPicker(llDXWrapper, graphicsDriverPickerRef[0], nextDXWrapper, nextDXWrapperConfig);
                }

                if (profileData.has("audioDriver")) {
                    AppUtils.setSpinnerSelectionFromIdentifier(sAudioDriver, profileData.getString("audioDriver"));
                }

                if (profileData.has("audioDriverConfig")) {
                    vAudioDriverConfig.setTag(profileData.getString("audioDriverConfig"));
                }

                if (profileData.has("box64Preset")) {
                    Box64PresetManager.loadSpinner(sBox64Preset, profileData.getString("box64Preset"));
                }

                if (profileData.has("wincomponents")) {
                    ((ViewGroup) findViewById(R.id.LLWinComponentsDirectX)).removeAllViews();
                    ((ViewGroup) findViewById(R.id.LLWinComponentsGeneral)).removeAllViews();
                    ContainerDetailFragment.createWinComponentsTab(getContentView(), profileData.getString("wincomponents"));
                }

                if (profileData.has("envVars")) {
                    envVarsView.setEnvVars(new EnvVars(profileData.getString("envVars")));
                }

                if (profileData.has("execArgs")) {
                    etExecArgs.setText(profileData.getString("execArgs"));
                }

                if (profileData.has("forceFullscreen")) {
                    cbForceFullscreen.setChecked(profileData.optBoolean("forceFullscreen", false));
                }

                if (profileData.has("dinputMapperType")) {
                    int mapperType = profileData.optInt("dinputMapperType", GamepadHandler.DINPUT_MAPPER_TYPE_XINPUT);
                    if (mapperType >= 0 && mapperType < sDInputMapperType.getCount()) {
                        sDInputMapperType.setSelection(mapperType);
                    }
                }
            }
            catch (JSONException e) {
                AppUtils.showToast(context, R.string.unable_to_import_game_profile);
            }
        };

        findViewById(R.id.BTStartStable).setOnClickListener((v) -> {
            applyProfile.apply(GameProfileManager.createStablePreset(context));
            AppUtils.showToast(context, R.string.profile_applied);
        });

        findViewById(R.id.BTStartPerf).setOnClickListener((v) -> {
            applyProfile.apply(GameProfileManager.createPerformancePreset(context));
            AppUtils.showToast(context, R.string.profile_applied);
        });

        findViewById(R.id.BTVbfiStable).setOnClickListener((v) -> {
            JSONObject vbfi = GameProfileManager.loadBundledVbfiPreset(context);
            if (vbfi != null) {
                applyProfile.apply(vbfi);
                AppUtils.showToast(context, R.string.profile_applied);
            }
            else AppUtils.showToast(context, R.string.unable_to_import_game_profile);
        });

        findViewById(R.id.BTExportGameProfile).setOnClickListener((v) -> {
            try {
                String exportName = etName.getText().toString().trim();
                if (exportName.isEmpty()) exportName = shortcut.name;
                JSONObject data = GameProfileManager.createProfileJson(
                        exportName,
                        PerformanceModeHelper.fromSpinnerIndex(sPerformanceMode.getSelectedItemPosition()),
                        ContainerDetailFragment.getScreenSize(getContentView()),
                        graphicsDriverPickerRef[0].getGraphicsDriver(),
                        graphicsDriverPickerRef[0].getGraphicsDriverConfig(),
                        dxwrapperPickerRef[0].getDXWrapper(),
                        dxwrapperPickerRef[0].getDXWrapperConfig(),
                        StringUtils.parseIdentifier(sAudioDriver.getSelectedItem()),
                        vAudioDriverConfig.getTag() != null ? vAudioDriverConfig.getTag().toString() : "",
                        Box64PresetManager.getSpinnerSelectedId(sBox64Preset),
                        ContainerDetailFragment.getWinComponents(getContentView()),
                        envVarsView.getEnvVars(),
                        etExecArgs.getText().toString(),
                        cbForceFullscreen.isChecked(),
                        sDInputMapperType.getSelectedItemPosition()
                );
                File exportedFile = GameProfileManager.exportProfile(context, exportName, data);
                if (exportedFile != null) {
                    String path = exportedFile.getPath();
                    int idx = path.indexOf(Environment.DIRECTORY_DOWNLOADS);
                    String relPath = idx >= 0 ? path.substring(idx) : path;
                    AppUtils.showToast(context, context.getString(R.string.game_profile_exported_to) + " " + relPath);
                }
            }
            catch (JSONException e) {}
        });

        findViewById(R.id.BTImportGameProfile).setOnClickListener((v) -> {
            if (context instanceof MainActivity) {
                ((MainActivity) context).setOpenFileCallback((uri) -> {
                    if (!isShowing()) return;
                    JSONObject imported = GameProfileManager.importProfile(context, uri);
                    if (imported != null) {
                        applyProfile.apply(imported);
                        AppUtils.showToast(context, R.string.game_profile_imported);
                    }
                    else AppUtils.showToast(context, R.string.unable_to_import_game_profile);
                });
                Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                intent.addCategory(Intent.CATEGORY_OPENABLE);
                intent.setType("*/*");
                ((Activity) context).startActivityForResult(intent, MainActivity.OPEN_FILE_REQUEST_CODE);
            }
        });

        findViewById(R.id.BTNameMenu).setOnClickListener((v) -> {
            File peFile = null;
            MSLink.LinkInfo linkInfo = MSLink.extractLinkInfo(shortcut.getLinkFile());
            if (linkInfo != null) peFile = new File(WineUtils.dosToUnixPath(linkInfo.targetPath, shortcut.container));
            if (peFile == null) return;

            PEParser.FileVersionInfo fileVersionInfo = PEParser.getFileVersionInfo(peFile);
            PopupMenu popupMenu = new PopupMenu(context, v);
            Menu menu = popupMenu.getMenu();

            if (fileVersionInfo != null) {
                if (fileVersionInfo.FileDescription != null && !fileVersionInfo.FileDescription.isEmpty())
                    menu.add(fileVersionInfo.FileDescription);
                if (fileVersionInfo.ProductName != null && !fileVersionInfo.ProductName.isEmpty() &&
                        !fileVersionInfo.ProductName.equals(fileVersionInfo.FileDescription))
                    menu.add(fileVersionInfo.ProductName);
                if (fileVersionInfo.OriginalFilename != null && !fileVersionInfo.OriginalFilename.isEmpty()) {
                    String origName = FileUtils.getBasename(fileVersionInfo.OriginalFilename);
                    if (!origName.isEmpty() && !origName.equals(fileVersionInfo.FileDescription)) {
                        menu.add(origName);
                    }
                }
            }

            String exeBasename = FileUtils.getBasename(peFile.getName());
            if (!exeBasename.isEmpty()) {
                boolean exists = false;
                for (int i = 0; i < menu.size(); i++) {
                    if (menu.getItem(i).getTitle().toString().equalsIgnoreCase(exeBasename)) {
                        exists = true;
                        break;
                    }
                }
                if (!exists) menu.add(exeBasename);
            }

            if (menu.size() > 0) {
                popupMenu.setOnMenuItemClickListener((menuItem) -> {
                    etName.setText(String.valueOf(menuItem.getTitle()));
                    return true;
                });
                popupMenu.show();
            }
        });

        findViewById(R.id.BTExtraArgsMenu).setOnClickListener((v) -> {
            PopupMenu popupMenu = new PopupMenu(context, v);
            popupMenu.inflate(R.menu.extra_args_popup_menu);
            popupMenu.setOnMenuItemClickListener((menuItem) -> {
                String value = String.valueOf(menuItem.getTitle());
                String execArgs = etExecArgs.getText().toString();
                if (!execArgs.contains(value)) etExecArgs.setText(!execArgs.isEmpty() ? execArgs+" "+value : value);
                return true;
            });
            popupMenu.show();
        });

        setOnConfirmCallback(() -> {
            String name = etName.getText().toString().trim();
            String graphicsDriver = graphicsDriverPickerRef[0].getGraphicsDriver();
            String dxwrapper = dxwrapperPickerRef[0].getDXWrapper();
            String dxwrapperConfig = dxwrapperPickerRef[0].getDXWrapperConfig();
            String graphicsDriverConfig = graphicsDriverPickerRef[0].getGraphicsDriverConfig();
            String audioDriverConfig = vAudioDriverConfig.getTag().toString();
            String audioDriver = StringUtils.parseIdentifier(sAudioDriver.getSelectedItem());
            String screenSize = ContainerDetailFragment.getScreenSize(getContentView());

            String execArgs = etExecArgs.getText().toString();
            shortcut.putExtra("execArgs", !execArgs.isEmpty() ? execArgs : null);
            shortcut.putExtra("screenSize", !screenSize.equals(shortcut.container.getScreenSize()) ? screenSize : null);
            shortcut.putExtra("graphicsDriver", !graphicsDriver.equals(shortcut.container.getGraphicsDriver()) ? graphicsDriver : null);
            shortcut.putExtra("dxwrapper", !dxwrapper.equals(shortcut.container.getDXWrapper()) ? dxwrapper : null);
            shortcut.putExtra("dxwrapperConfig", !dxwrapperConfig.equals(shortcut.container.getDXWrapperConfig()) ? dxwrapperConfig : null);
            shortcut.putExtra("graphicsDriverConfig", !graphicsDriverConfig.equals(shortcut.container.getGraphicsDriverConfig()) ? graphicsDriverConfig : null);
            shortcut.putExtra("audioDriver", !audioDriver.equals(shortcut.container.getAudioDriver())? audioDriver : null);
            shortcut.putExtra("audioDriverConfig", !audioDriverConfig.equals(shortcut.container.getAudioDriverConfig()) ? audioDriverConfig : null);
            shortcut.putExtra("forceFullscreen", cbForceFullscreen.isChecked() ? "1" : null);

            String performanceMode = PerformanceModeHelper.fromSpinnerIndex(sPerformanceMode.getSelectedItemPosition());
            shortcut.putExtra("performanceMode", !performanceMode.equals(shortcut.container.getPerformanceMode()) ? performanceMode : null);

            String wincomponents = ContainerDetailFragment.getWinComponents(getContentView());
            shortcut.putExtra("wincomponents", !wincomponents.equals(shortcut.container.getWinComponents()) ? wincomponents : null);

            String envVars = envVarsView.getEnvVars();
            shortcut.putExtra("envVars", !envVars.isEmpty() ? envVars : null);

            String box64Preset = Box64PresetManager.getSpinnerSelectedId(sBox64Preset);
            shortcut.putExtra("box64Preset", !box64Preset.equals(shortcut.container.getBox64Preset()) ? box64Preset : null);

            ArrayList<ControlsProfile> profiles = inputControlsManager.getProfiles(true);
            int controlsProfile = sControlsProfile.getSelectedItemPosition() > 0 ? profiles.get(sControlsProfile.getSelectedItemPosition()-1).id : 0;
            shortcut.putExtra("controlsProfile", controlsProfile > 0 ? String.valueOf(controlsProfile) : null);

            int dinputMapperType = sDInputMapperType.getSelectedItemPosition();
            shortcut.putExtra("dinputMapperType", dinputMapperType != GamepadHandler.DINPUT_MAPPER_TYPE_XINPUT ? String.valueOf(dinputMapperType) : null);

            shortcut.saveData();
            if (!shortcut.name.equals(name) && !name.isEmpty()) renameShortcut(name);

            boolean requireRestart = graphicsDriver.equals(GraphicsDrivers.VORTEK) && VortekConfigDialog.isRequireRestart(oldGraphicsDriverConfig, graphicsDriverConfig);
            if (requireRestart) ContentDialog.confirm(context, R.string.the_settings_have_been_changed_do_you_want_to_restart_the_app, () -> AppUtils.restartApplication(context));
        });
    }

    private interface ProfileApplier {
        void apply(JSONObject profileData);
    }

    private void renameShortcut(String newName) {
        newName = StringUtils.clearReservedChars(newName);
        File parent = shortcut.file.getParentFile();
        File newFile = new File(parent, newName+".desktop");
        if (!newFile.isFile()) shortcut.file.renameTo(newFile);

        File linkFile = new File(parent, shortcut.name+".lnk");
        if (linkFile.isFile()) {
            newFile = new File(parent, newName+".lnk");
            if (!newFile.isFile()) linkFile.renameTo(newFile);
        }
        fragment.refreshContent();
    }

    private EnvVarsView createEnvVarsTab() {
        final View view = getContentView();
        final Context context = view.getContext();
        final EnvVarsView envVarsView = view.findViewById(R.id.EnvVarsView);
        envVarsView.setEnvVars(new EnvVars(shortcut.getExtra("envVars")));
        view.findViewById(R.id.BTAddEnvVar).setOnClickListener((v) -> (new AddEnvVarDialog(context, envVarsView)).show());
        return envVarsView;
    }

    private void loadControlsProfileSpinner(Spinner spinner, String selectedValue) {
        final Context context = fragment.getContext();
        final ArrayList<ControlsProfile> profiles = inputControlsManager.getProfiles(true);
        ArrayList<String> values = new ArrayList<>();
        values.add(context.getString(R.string.none));

        int selectedPosition = 0;
        int selectedId = Integer.parseInt(selectedValue);
        for (int i = 0; i < profiles.size(); i++) {
            ControlsProfile profile = profiles.get(i);
            if (profile.id == selectedId) selectedPosition = i + 1;
            values.add(profile.getName());
        }

        spinner.setAdapter(new ArrayAdapter<>(context, android.R.layout.simple_spinner_dropdown_item, values));
        spinner.setSelection(selectedPosition, false);
    }
}
