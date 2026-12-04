package com.DBMS_WEEKEND.Hotel_Management_System_Spring.service;

import com.DBMS_WEEKEND.Hotel_Management_System_Spring.dto.RoomDtos.*;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.model.Room;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.model.RoomType;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.exception.BadRequestException;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.exception.ResourceNotFoundException;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.repository.RoomRepository;
import com.DBMS_WEEKEND.Hotel_Management_System_Spring.repository.RoomTypeRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class RoomService {

    private static final Set<String> VALID_ROOM_STATUSES =
            Set.of("AVAILABLE", "OCCUPIED", "MAINTENANCE", "CLEANING");

    private final RoomRepository roomRepository;
    private final RoomTypeRepository roomTypeRepository;
    private final SimpMessagingTemplate messagingTemplate;

    public List<RoomTypeResponse> getAllRoomTypes() {
        return roomTypeRepository.findAll().stream()
                .map(rt -> new RoomTypeResponse(
                        rt.getRoomTypeId(),
                        rt.getTypeName(),
                        rt.getDescription(),
                        rt.getBaseRate(),
                        rt.getMaxOccupancy(),
                        rt.getImageUrl()
                ))
                .toList();
    }

    @Transactional
    public RoomTypeResponse createRoomType(RoomTypeRequest req) {
        if (roomTypeRepository.existsByTypeName(req.typeName())) {
            throw new BadRequestException("Room type already exists: " + req.typeName());
        }
        RoomType saved = roomTypeRepository.save(RoomType.builder()
                .typeName(req.typeName())
                .description(req.description())
                .baseRate(req.baseRate())
                .maxOccupancy(req.maxOccupancy())
                .imageUrl(req.imageUrl())
                .build());
        return new RoomTypeResponse(
                saved.getRoomTypeId(),
                saved.getTypeName(),
                saved.getDescription(),
                saved.getBaseRate(),
                saved.getMaxOccupancy(),
                saved.getImageUrl()
        );
    }

    public List<RoomResponse> getAllRooms() {
        return roomRepository.findAllWithRoomType().stream()
                .map(this::toRoomResponse)
                .toList();
    }

    @Transactional
    public RoomResponse createRoom(RoomRequest req) {
        if (roomRepository.existsByRoomNumber(req.roomNumber())) {
            throw new BadRequestException("Room number already exists: " + req.roomNumber());
        }
        RoomType roomType = roomTypeRepository.findById(req.roomTypeId())
                .orElseThrow(() -> new ResourceNotFoundException("RoomType not found: " + req.roomTypeId()));

        Room saved = roomRepository.save(Room.builder()
                .roomType(roomType)
                .roomNumber(req.roomNumber())
                .floorNumber(req.floorNumber())
                .status("AVAILABLE")
                .imageUrl(req.imageUrl())
                .build());

        RoomResponse response = toRoomResponse(saved);
        messagingTemplate.convertAndSend("/topic/rooms", response);
        return response;
    }

    @Transactional
    public RoomTypeResponse updateRoomType(Integer roomTypeId, RoomTypeRequest req) {
        RoomType rt = roomTypeRepository.findById(roomTypeId)
                .orElseThrow(() -> new ResourceNotFoundException("RoomType not found: " + roomTypeId));
        rt.setTypeName(req.typeName());
        rt.setDescription(req.description());
        rt.setBaseRate(req.baseRate());
        rt.setMaxOccupancy(req.maxOccupancy());
        if (req.imageUrl() != null && !req.imageUrl().isBlank()) {
            rt.setImageUrl(req.imageUrl());
        }
        RoomType saved = roomTypeRepository.save(rt);
        return new RoomTypeResponse(
                saved.getRoomTypeId(),
                saved.getTypeName(),
                saved.getDescription(),
                saved.getBaseRate(),
                saved.getMaxOccupancy(),
                saved.getImageUrl()
        );
    }

    @Transactional
    public RoomResponse updateRoom(Integer roomId, RoomRequest req) {
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Room not found: " + roomId));
        RoomType roomType = roomTypeRepository.findById(req.roomTypeId())
                .orElseThrow(() -> new ResourceNotFoundException("RoomType not found: " + req.roomTypeId()));
        room.setRoomType(roomType);
        room.setRoomNumber(req.roomNumber());
        room.setFloorNumber(req.floorNumber());
        if (req.imageUrl() != null && !req.imageUrl().isBlank()) {
            room.setImageUrl(req.imageUrl());
        }
        Room saved = roomRepository.save(room);
        RoomResponse response = toRoomResponse(saved);
        messagingTemplate.convertAndSend("/topic/rooms", response);
        return response;
    }

    @Transactional
    public RoomResponse updateRoomStatus(Integer roomId, String status) {
        String normalized = status.toUpperCase();
        if (!VALID_ROOM_STATUSES.contains(normalized)) {
            throw new BadRequestException("Invalid room status: " + status);
        }
        Room room = roomRepository.findById(roomId)
                .orElseThrow(() -> new ResourceNotFoundException("Room not found: " + roomId));
        room.setStatus(normalized);
        Room saved = roomRepository.save(room);

        RoomResponse response = toRoomResponse(saved);
        messagingTemplate.convertAndSend("/topic/rooms", response);
        return response;
    }

    private RoomResponse toRoomResponse(Room r) {
        return new RoomResponse(
                r.getRoomId(),
                r.getRoomType().getRoomTypeId(),
                r.getRoomType().getTypeName(),
                r.getRoomType().getBaseRate(),
                r.getRoomType().getMaxOccupancy(),
                r.getRoomNumber(),
                r.getFloorNumber(),
                r.getStatus(),
                r.getImageUrl()
        );
    }
}
