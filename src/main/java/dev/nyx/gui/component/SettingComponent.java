package dev.nyx.gui.component;

import dev.nyx.setting.Setting;

public abstract class SettingComponent<S extends Setting<?>> extends Component {
    protected final S setting;

    protected SettingComponent(S setting) { this.setting = setting; }

    @Override public boolean isVisible() { return setting.isVisible(); }
    @Override public Setting<?> getSetting() { return setting; }
}
