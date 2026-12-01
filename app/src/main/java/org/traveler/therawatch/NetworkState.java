package org.traveler.therawatch;

import android.content.Context;
import android.net.*;

final class NetworkState {
 static boolean available(Context context, Network assigned) {
  ConnectivityManager manager=context.getSystemService(ConnectivityManager.class);
  Network network=assigned!=null?assigned:manager.getActiveNetwork();
  NetworkCapabilities caps=manager.getNetworkCapabilities(network);
  return caps!=null&&caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
      &&caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED);
 }
}
