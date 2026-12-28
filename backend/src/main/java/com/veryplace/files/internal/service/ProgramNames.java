package com.veryplace.files.internal.service;

import java.util.Locale;
import java.util.Set;
import org.springframework.util.StringUtils;

/**
 * Knows files that can run on a device after one or two clicks. The name decides and not the content, because a device
 * also looks only at the ending.
 */
final class ProgramNames {

    /**
     * Based on the types that Gmail refuses, with some more for macOS, Android and Linux. From top to bottom: programs and
     * installers for Windows, scripts, files that start something else or change settings, whole disks, and other systems.
     */
    private static final Set<String> ENDINGS = Set.of("""
            exe com scr pif cpl dll ocx sys drv msi msp mst msix msixbundle appx appxbundle appinstaller application xll ex ex_
            bat cmd ps1 psm1 vb vbe vbs js jse mjs ws wsc wsf wsh hta sct shb nsh msc chm hlp gadget
            lnk url scf reg inf ins isp jnlp diagcab diagcfg diagpkg library-ms search-ms settingcontent-ms mde ade adp
            iso img vhd vhdx cab
            jar dmg pkg command workflow apk xapk apkm apks aab ipa deb rpm appimage run
            """.strip().split("\\s+"));

    private ProgramNames() {}

    static boolean isProgram(String fileName) {
        // Windows leaves out dots and spaces at the end, so "game.exe." is also a program.
        String name = fileName.replaceAll("[.\\s]+$", "");
        String ending = StringUtils.getFilenameExtension(name);

        return ending != null && ENDINGS.contains(ending.toLowerCase(Locale.ROOT));
    }
}
