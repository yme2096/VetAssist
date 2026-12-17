package com.vetassist.service;

import com.vetassist.entity.*;
import com.vetassist.repository.*;
import org.junit.jupiter.api.*;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import java.awt.image.BufferedImage;
import javax.imageio.ImageIO;
import java.io.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AnimalPhotoServiceTest {
    @AfterEach void clear(){SecurityContextHolder.clearContext();}
    @Test void acceptsRasterAndRejectsInvalidContent() throws Exception {
        ByteArrayOutputStream bytes=new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(20,10,BufferedImage.TYPE_INT_RGB),"jpeg",bytes);
        byte[] clean=AnimalPhotoService.sanitize(bytes.toByteArray());
        BufferedImage image=ImageIO.read(new ByteArrayInputStream(clean));
        assertEquals(20,image.getWidth());assertEquals(10,image.getHeight());
        assertThrows(IllegalArgumentException.class,()->AnimalPhotoService.sanitize("<svg/>".getBytes()));
        assertThrows(IllegalArgumentException.class,()->AnimalPhotoService.sanitize(new byte[2_000_001]));
        assertThrows(IllegalArgumentException.class,()->AnimalPhotoService.sanitize(new byte[]{(byte)255,(byte)216,(byte)255}));
    }
    @Test void anotherFarmersPhotoCannotBeReadOrChanged(){
        AnimalRepository animals=mock(AnimalRepository.class);AnimalPhotoRepository photos=mock(AnimalPhotoRepository.class);
        AppUserRepository users=mock(AppUserRepository.class);CredentialFileScanner scanner=mock(CredentialFileScanner.class);
        AppUser farmer=new AppUser();farmer.id=1L;farmer.role=UserRole.FARMER;
        SecurityContextHolder.getContext().setAuthentication(new UsernamePasswordAuthenticationToken("farmer@example.test",""));
        when(users.findByEmail("farmer@example.test")).thenReturn(Optional.of(farmer));
        when(animals.findByIdAndOwner_Id(2L,1L)).thenReturn(Optional.empty());
        AnimalPhotoService service=new AnimalPhotoService(animals,photos,users,scanner);
        assertThrows(NoSuchElementException.class,()->service.get(2L));
        assertThrows(NoSuchElementException.class,()->service.save(2L,new byte[0]));
        assertThrows(NoSuchElementException.class,()->service.delete(2L));
        verifyNoInteractions(photos,scanner);
    }
}
