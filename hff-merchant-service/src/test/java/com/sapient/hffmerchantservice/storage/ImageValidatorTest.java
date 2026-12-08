package com.sapient.hffmerchantservice.storage;

import com.sapient.hffmerchantservice.web.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockMultipartFile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ImageValidatorTest {

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0x0D};

    @Test
    void acceptsRealPngAndIgnoresUploadedName() {
        MockMultipartFile file = new MockMultipartFile("image", "../../etc/passwd.png", "image/png", PNG);
        String name = ImageValidator.validateAndName(file);
        assertThat(name).matches("[0-9a-f\\-]{36}\\.png");
    }

    @Test
    void rejectsFileThatOnlyClaimsToBeAnImage() {
        MockMultipartFile file = new MockMultipartFile("image", "x.png", "image/png",
                "<script>alert(1)</script>".getBytes());
        assertThatThrownBy(() -> ImageValidator.validateAndName(file)).isInstanceOf(ApiException.class);
    }

    @Test
    void rejectsOtherTypes() {
        MockMultipartFile file = new MockMultipartFile("image", "x.svg", "image/svg+xml", PNG);
        assertThatThrownBy(() -> ImageValidator.validateAndName(file)).isInstanceOf(ApiException.class);
    }
}
