package com.roomies.api.controller;

import com.roomies.api.enums.RequestStatus;
import com.roomies.api.model.Roommate;
import com.roomies.api.model.request.BlockRequest;
import com.roomies.api.model.request.RoommateMatchRequest;
import com.roomies.api.service.RoommateService;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertSame;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class RoommateControllerTest {

    @Test
    void delegatesProfileAndMutationEndpoints() {
        RoommateService service = mock(RoommateService.class);
        RoommateController controller = new RoommateController(service);
        RoommateMatchRequest match = new RoommateMatchRequest("user", "requested", "hello", RequestStatus.PENDING);
        Map<String, Object> update = Map.of("FIRST_NAME", "Ada");
        BlockRequest block = new BlockRequest("blocked", "reason");
        Roommate profile = Roommate.builder().id("user").build();
        when(service.getProfile("user")).thenReturn(profile);

        assertSame(profile, controller.getUserProfile("user").getBody());
        controller.updateProfile("user", update);
        controller.requestRoommate(match);
        controller.acceptRequest(match);
        controller.increaseViewerShip("user", "viewed");
        controller.blockRoommate("user", block);

        verify(service).updateProfile("user", update);
        verify(service).requestRoommate(match);
        verify(service).updateRequest(match);
        verify(service).incrementViewership("user", "viewed");
        verify(service).blockRoommate("user", block);
    }
}
