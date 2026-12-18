module.exports = function homeAddresses(interfaces) {
  const candidates = Object.entries(interfaces).flatMap(([name, rows]) =>
    (rows || []).filter(n => !n.internal && n.family === 'IPv4' &&
      /^(10\.|192\.168\.|172\.(1[6-9]|2\d|3[01])\.)/.test(n.address))
      .map(n => ({ip:n.address, virtual:/^(tun|tap|wg|utun)|vpn|wireguard|virtualbox|vethernet|vmware|tailscale|zerotier/i.test(name)})))
  const home = candidates.filter(n => !n.virtual)
  return [...new Set((home.length ? home : candidates).map(n => n.ip))]
}
