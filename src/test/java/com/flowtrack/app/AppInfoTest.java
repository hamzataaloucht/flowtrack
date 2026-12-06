
package com.flowtrack.app;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class AppInfoTest {

    @Test
    void windowTitle_withoutUser_isJustTheAppName() {
        assertEquals("FlowTrack", AppInfo.windowTitle(null));
        assertEquals("FlowTrack", AppInfo.windowTitle("   "));
    }

    @Test
    void windowTitle_withUser_addsTheUserName() {
        assertEquals("FlowTrack - hamza", AppInfo.windowTitle(" hamza "));
    }

    @Test
    void about_givesTheReleaseVersion() {
        assertEquals("FlowTrack 1.0.0 – issue tracker with Kanban board and custom workflows", AppInfo.about());
    }
}
