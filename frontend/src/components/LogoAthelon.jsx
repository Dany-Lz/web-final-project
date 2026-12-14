export default function LogoAthelon({ size = 32, className = '', title }) {
  const clases = ['logo-athelon', className].filter(Boolean).join(' ');

  return (
    <svg
      className={clases}
      width={size}
      height={size}
      viewBox="0 0 48 48"
      fill="none"
      xmlns="http://www.w3.org/2000/svg"
      role={title ? 'img' : undefined}
      aria-hidden={title ? undefined : 'true'}
    >
      {title && <title>{title}</title>}
      <circle cx="30" cy="9" r="4" fill="currentColor" />
      <g
        stroke="currentColor"
        strokeWidth="5"
        strokeLinecap="round"
        strokeLinejoin="round"
      >
        <path d="M27.5 15.5 27 27.5" />
        <path d="M27 19 36 15" />
        <path d="M26.5 20 18 25" />
        <path d="M27.5 27.5 36 38" />
        <path d="M27 27.5 17 35" />
        <path d="M36 38 40 37" />
        <path d="M17 35 13 38" />
      </g>
    </svg>
  );
}
