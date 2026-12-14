import { useContext } from 'react';
import { ContextoI18n } from './contextoI18n.js';

export function useI18n() {
  return useContext(ContextoI18n);
}
