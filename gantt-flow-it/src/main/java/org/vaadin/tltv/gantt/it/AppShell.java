package org.vaadin.tltv.gantt.it;

import com.vaadin.flow.component.page.AppShellConfigurator;

/**
 * Without an app shell Vaadin loads Aura theme automatically. The theme is
 * loaded by {@link CaptionGridView} instead, so that it can be switched.
 */
public class AppShell implements AppShellConfigurator {

}
