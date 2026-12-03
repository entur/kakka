package no.entur.kakka.services;

import com.google.cloud.storage.Storage;
import no.entur.kakka.repository.BlobStoreRepository;
import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;

import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class BlobStoreServiceTest {

    private final BlobStoreRepository repository = mock(BlobStoreRepository.class);
    private final Storage storage = mock(Storage.class);
    private final Storage targetStorage = mock(Storage.class);

    @Test
    void springConfiguresTheRepository() {
        new ApplicationContextRunner()
                .withBean(BlobStoreRepository.class, () -> repository)
                .withBean("storage", Storage.class, () -> storage)
                .withBean("targetStorage", Storage.class, () -> targetStorage)
                .withBean(BlobStoreService.class)
                .withPropertyValues(
                        "blobstore.gcs.container.name=kakka",
                        "blobstore.gcs.target-container.name=marduk",
                        "blobstore.gcs.source.container.name=kingu")
                .run(context -> {
                    context.getBean(BlobStoreService.class);
                    verify(repository).setStorage(storage);
                    verify(repository).setTargetStorage(targetStorage);
                    verify(repository).setContainerName("kakka");
                    verify(repository).setKinguContainerName("kingu");
                    verify(repository).setTargetContainerName("marduk");
                });
    }
}
