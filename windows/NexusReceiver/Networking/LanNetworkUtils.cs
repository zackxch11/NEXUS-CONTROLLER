using System.Net;
using System.Net.NetworkInformation;
using System.Net.Sockets;

namespace NexusReceiver.Networking;

public static class LanNetworkUtils
{
    public static bool IsPrivateLanIpv4(IPAddress ip)
    {
        if (ip.AddressFamily != AddressFamily.InterNetwork) return false;
        byte[] b = ip.GetAddressBytes();
        return b[0] == 10
            || (b[0] == 172 && b[1] >= 16 && b[1] <= 31)
            || (b[0] == 192 && b[1] == 168)
            || IPAddress.IsLoopback(ip);
    }

    public static string DetectPrimaryLanIp()
    {
        foreach (var ni in NetworkInterface.GetAllNetworkInterfaces())
        {
            if (ni.OperationalStatus != OperationalStatus.Up) continue;
            if (ni.NetworkInterfaceType is NetworkInterfaceType.Loopback or NetworkInterfaceType.Tunnel) continue;

            foreach (var ua in ni.GetIPProperties().UnicastAddresses)
            {
                if (ua.Address.AddressFamily == AddressFamily.InterNetwork && IsPrivateLanIpv4(ua.Address))
                {
                    return ua.Address.ToString();
                }
            }
        }
        return "127.0.0.1";
    }
}
