package org.leavesmc.leaves.profile;

import com.destroystokyo.paper.profile.PaperServicesDiscoveryService;
import com.mojang.authlib.minecraft.SessionService;
import com.mojang.authlib.services.response.discovery.DiscoveryResponse;

import java.net.Proxy;
import java.util.function.Supplier;

public class LeavesAuthenticationService extends PaperServicesDiscoveryService {

    public LeavesAuthenticationService(Proxy proxy, boolean servicesKeySetEnabled, Supplier<DiscoveryResponse> discoverySupplier) {
        super(proxy, servicesKeySetEnabled, discoverySupplier);
    }

    public static LeavesAuthenticationService create(final Proxy proxy) {
        return new LeavesAuthenticationService(proxy, true, createDiscoverySupplier(proxy, determineEnvironment()));
    }

    @Override
    public SessionService createMinecraftSessionService() {
        return new LeavesMinecraftSessionService(this.getServicesKeySet(), this.getProxy(), this);
    }
}
