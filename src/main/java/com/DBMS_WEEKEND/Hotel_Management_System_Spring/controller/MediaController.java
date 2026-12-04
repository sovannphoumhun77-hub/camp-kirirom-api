package com.DBMS_WEEKEND.Hotel_Management_System_Spring.controller;

import com.DBMS_WEEKEND.Hotel_Management_System_Spring.exception.ResourceNotFoundException;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.model.Room;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.model.RoomType;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.model.User;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.repository.RoomRepository;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.repository.RoomTypeRepository;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.repository.UserRepository;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.service.StorageService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.ResponseBytes;
import software.amazon.awssdk.services.s3.model.GetObjectResponse;

import java.util.Map;

@RestController
@RequestMapping("/api/media")
@RequiredArgsConstructor
public class MediaController {

    private final StorageService storageService;
    private final UserRepository userRepository;
    private final RoomRepository roomRepository;
    private final RoomTypeRepository roomTypeRepository;

    @PostMapping("/upload/avatar")
    @Transactional
    public ResponseEntity<Map<String, String>> uploadAvatar(
            @RequestParam("file") MultipartFile file,
            Authentication auth
    ) {
        User user = userRepository.findByUsername(auth.getName())
                .orElseThrow(() -> new ResourceNotFoundException("User not found"));

        String url = storageService.uploadImage(file, "avatars");
        user.setAvatarUrl(url);
        userRepository.save(user);

        return ResponseEntity.ok(Map.of("avatarUrl", url));
    }

    @PostMapping("/upload/room/{roomId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    @Transactional
    public ResponseEntity<Map<String, String>> uploadRoomPhoto(
            @PathVariable Integer roomId,
            @RequestParam("file") MultipartFile file
    ) {
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Room not found: " + roomId));

        String url = storageService.uploadImage(file, "rooms");
        room.setImageUrl(url);
        roomRepository.save(room);

        return ResponseEntity.ok(Map.of("imageUrl", url));
    }

    @PostMapping("/upload/room-type/{roomTypeId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'RECEPTIONIST')")
    @Transactional
    public ResponseEntity<Map<String, String>> uploadRoomTypePhoto(
            @PathVariable Integer roomTypeId,
            @RequestParam("file") MultipartFile file
    ) {
        RoomType roomType = roomTypeRepository.findById(roomTypeId)
                .orElseThrow(() -> new ResourceNotFoundException("RoomType not found: " + roomTypeId));

        String url = storageService.uploadImage(file, "room-types");
        roomType.setImageUrl(url);
        roomTypeRepository.save(roomType);

        return ResponseEntity.ok(Map.of("imageUrl", url));
    }

    @GetMapping("/files/{folder}/{filename}")
    public ResponseEntity<byte[]> serveFile(
            @PathVariable String folder,
            @PathVariable String filename
    ) {
        ResponseBytes<GetObjectResponse> obj = storageService.downloadFile(folder + "/" + filename);
        String contentType = obj.response().contentType();
        MediaType mediaType = contentType != null ? MediaType.parseMediaType(contentType) : MediaType.IMAGE_JPEG;
        return ResponseEntity.ok().contentType(mediaType).body(obj.asByteArray());
    }
}
