package com.veryplace.profiles.internal.service;

import com.veryplace.export.ExportFiles;
import com.veryplace.export.ExportPart;
import com.veryplace.profiles.internal.persistence.Profile;
import com.veryplace.profiles.internal.persistence.ProfileLink;
import com.veryplace.profiles.internal.persistence.ProfileRepository;
import com.veryplace.sharing.SharedItemKind;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

/** Only for a user who changed something. The name and the photo are in the files of the account. */
@Component
@RequiredArgsConstructor
class ProfileExport implements ExportPart {

    private final ProfileRepository profiles;
    private final MyProfileService service;

    @Override
    public void write(UUID accountId, ExportFiles files) {
        if (profiles.findSaved(accountId).isPresent()) {
            files.addJson("public-profile", ExportedProfile.from(service.find(accountId)));
        }
    }

    private record ExportedProfile(
            boolean isOn, String about, boolean showsPhoto, List<ProfileLink> links, List<ExportedThing> things) {

        static ExportedProfile from(MyProfile found) {
            Profile profile = found.profile();

            return new ExportedProfile(
                    profile.isOn(),
                    profile.about(),
                    profile.showsPhoto(),
                    found.links(),
                    found.things().stream()
                            .map(shown -> new ExportedThing(
                                    shown.kind(),
                                    shown.thing().name(),
                                    shown.link().path()))
                            .toList());
        }
    }

    private record ExportedThing(SharedItemKind kind, String name, String link) {}
}
