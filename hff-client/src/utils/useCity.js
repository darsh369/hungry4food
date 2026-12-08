import { useEffect, useState } from 'react';
import { getCities } from 'api/search';

const KEY = 'hff_city';

/** Available cities plus the user's chosen one (remembered in this browser). */
export default function useCity(preferred) {
  const [cities, setCities] = useState([]);
  const [city, setCityState] = useState(() => {
    try {
      return preferred || window.localStorage.getItem(KEY) || undefined;
    } catch {
      return preferred;
    }
  });

  useEffect(() => {
    let active = true;
    getCities()
      .then((list) => {
        if (!active) return;
        setCities(list);
        setCityState((current) => (current && list.includes(current) ? current : list[0]));
      })
      .catch(() => setCities([]));
    return () => {
      active = false;
    };
  }, []);

  const setCity = (c) => {
    setCityState(c);
    try {
      window.localStorage.setItem(KEY, c);
    } catch {
      // ignore
    }
  };

  return { cities, city, setCity };
}
