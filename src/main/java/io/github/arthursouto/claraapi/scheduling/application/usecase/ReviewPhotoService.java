package io.github.arthursouto.claraapi.scheduling.application.usecase;

import io.github.arthursouto.claraapi.identity.application.usecase.Administrators;
import io.github.arthursouto.claraapi.scheduling.application.port.in.ReviewPhotoUseCase;
import io.github.arthursouto.claraapi.messaging.application.port.out.ConversationArchive;
import io.github.arthursouto.claraapi.scheduling.application.port.out.PhotoReviews;
import io.github.arthursouto.claraapi.messaging.application.port.out.PhotoSource;
import io.github.arthursouto.claraapi.identity.application.port.out.UserRepository;
import io.github.arthursouto.claraapi.shared.domain.exceptions.ResourceNotFoundException;
import java.util.UUID;

public class ReviewPhotoService implements ReviewPhotoUseCase {

    private static final String NO_PHOTO = "This appointment has no photo";

    private final PhotoReviews reviews;
    private final PhotoSource source;
    private final ConversationArchive archive;
    private final UserRepository users;

    public ReviewPhotoService(
            PhotoReviews reviews, PhotoSource source, ConversationArchive archive, UserRepository users) {
        this.reviews = reviews;
        this.source = source;
        this.archive = archive;
        this.users = users;
    }

    @Override
    public byte[] photo(long appointment) {
        String id = reviews.photoOf(appointment).orElseThrow(() -> new ResourceNotFoundException(NO_PHOTO));
        // The kept copy; the channel is asked only for one that could not be copied when it arrived.
        return archive.attachment(id).orElseGet(() -> source.fetch(id));
    }

    @Override
    public void review(UUID actor, long appointment, boolean approved) {
        Administrators.require(users, actor);
        if (!reviews.review(appointment, approved)) {
            throw new ResourceNotFoundException(NO_PHOTO);
        }
    }
}
