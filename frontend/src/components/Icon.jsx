const paths = {
  heartPulse: <><path d="M20.8 8.6c0 5.4-8.8 11-8.8 11s-8.8-5.6-8.8-11A4.6 4.6 0 0 1 12 6.3a4.6 4.6 0 0 1 8.8 2.3Z"/><path d="M3.5 12h4l2-3.5 3.1 7 2.1-3.5h5.8"/></>,
  pin: <><path d="M20 10.2c0 5.4-8 11.3-8 11.3S4 15.6 4 10.2a8 8 0 1 1 16 0Z"/><circle cx="12" cy="10" r="2.5"/></>,
  animal: <><path d="M6 9.5 3 7.2l.8-2.5L9 7m9 2.5 3-2.3-.8-2.5L15 7"/><path d="M6 10c0-2.2 2.4-3.5 6-3.5s6 1.3 6 3.5v5.2c0 2-2.6 3.3-6 3.3s-6-1.3-6-3.3Z"/><path d="M8.8 12h.01m6.4 0h.01M9.5 15c.7.6 1.5.9 2.5.9s1.8-.3 2.5-.9M12 6V3m-2 0h4"/></>,
  records: <><path d="M7 4h10a2 2 0 0 1 2 2v14H5V6a2 2 0 0 1 2-2Z"/><path d="M9 4.5V3h6v1.5M8.5 9h7M8.5 13h7M8.5 17h4"/></>,
  farm: <><path d="m3 10 9-7 9 7v10H3Z"/><path d="M8 20v-7h8v7M3 10h18"/></>,
  shield: <><path d="M12 3 20 6v5c0 5-3.5 8.7-8 10-4.5-1.3-8-5-8-10V6Z"/><path d="m8.5 12 2.2 2.2 4.8-5"/></>,
  calendar: <><rect x="3" y="5" width="18" height="16" rx="2"/><path d="M16 3v4M8 3v4M3 10h18m-13 4h2m3 0h2m-7 3h2"/></>,
  menu: <><path d="M4 7h16M4 12h16M4 17h16"/></>,
  close: <><path d="m6 6 12 12M18 6 6 18"/></>,
  arrow: <><path d="M5 12h14m-6-6 6 6-6 6"/></>,
  clock: <><circle cx="12" cy="12" r="9"/><path d="M12 7v5l3 2"/></>,
  chat: <><path d="M20 11.5a7.5 7.5 0 0 1-7.5 7.5H6l-3 2v-7.5A7.5 7.5 0 1 1 20 11.5Z"/><path d="M8 11h.01M12 11h.01M16 11h.01"/></>,
  user: <><circle cx="12" cy="8" r="3.5"/><path d="M4 21a8 8 0 0 1 16 0"/></>,
  sparkle: <><path d="m12 3 1.5 5.5L19 10l-5.5 1.5L12 17l-1.5-5.5L5 10l5.5-1.5Z"/><path d="m19 16 .7 2.3L22 19l-2.3.7L19 22l-.7-2.3L16 19l2.3-.7Z"/></>,
  warning: <><path d="M10.3 4.5 2.8 18a2 2 0 0 0 1.8 3h14.8a2 2 0 0 0 1.8-3L13.7 4.5a2 2 0 0 0-3.4 0Z"/><path d="M12 9v4m0 3h.01"/></>,
  check: <path d="m5 12 4 4L19 6"/>,
};

export default function Icon({name, size=20, className='', ...props}) {
  return <svg aria-hidden="true" className={`icon ${className}`} width={size} height={size} viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" strokeLinecap="round" strokeLinejoin="round" focusable="false" {...props}>{paths[name]||paths.sparkle}</svg>;
}
