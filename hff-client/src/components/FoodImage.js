import { useState } from 'react';

/** Shows the image, or a coloured placeholder with initials when there is none (or it fails to load). */
const FoodImage = ({ src, alt, className = '' }) => {
  const [failed, setFailed] = useState(false);
  if (!src || failed) {
    const initials = (alt || '?')
      .split(' ')
      .slice(0, 2)
      .map((w) => w[0])
      .join('')
      .toUpperCase();
    return (
      <div
        className={`flex items-center justify-center bg-gradient-to-br from-brand-light to-orange-100 text-brand font-bold ${className}`}
        aria-label={alt}
      >
        {initials}
      </div>
    );
  }
  return <img src={src} alt={alt} className={`object-cover ${className}`} onError={() => setFailed(true)} />;
};

export default FoodImage;
