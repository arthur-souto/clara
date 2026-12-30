import layoutDashboard from 'lucide-static/icons/layout-dashboard.svg';
import calendarDays from 'lucide-static/icons/calendar-days.svg';
import calendarPlus from 'lucide-static/icons/calendar-plus.svg';
import calendarCheck from 'lucide-static/icons/calendar-check.svg';
import fileSpreadsheet from 'lucide-static/icons/file-spreadsheet.svg';
import panelLeft from 'lucide-static/icons/panel-left.svg';
import download from 'lucide-static/icons/download.svg';
import refreshCw from 'lucide-static/icons/refresh-cw.svg';
import link from 'lucide-static/icons/link.svg';
import copy from 'lucide-static/icons/copy.svg';
import check from 'lucide-static/icons/check.svg';
import externalLink from 'lucide-static/icons/external-link.svg';
import clock from 'lucide-static/icons/clock.svg';
import triangleAlert from 'lucide-static/icons/triangle-alert.svg';
import logOut from 'lucide-static/icons/log-out.svg';
import userRound from 'lucide-static/icons/user-round.svg';
import imageUp from 'lucide-static/icons/image-up.svg';
import upload from 'lucide-static/icons/upload.svg';
import userPlus from 'lucide-static/icons/user-plus.svg';
import pencil from 'lucide-static/icons/pencil.svg';
import trash from 'lucide-static/icons/trash-2.svg';
import shield from 'lucide-static/icons/shield.svg';
import contact from 'lucide-static/icons/contact.svg';
import piggyBank from 'lucide-static/icons/piggy-bank.svg';
import messageCircle from 'lucide-static/icons/message-circle.svg';
import headset from 'lucide-static/icons/headset.svg';

export const ICONS = {
  piggyBank,
  messageCircle,
  headset,
  layoutDashboard,
  calendarDays,
  calendarPlus,
  calendarCheck,
  fileSpreadsheet,
  panelLeft,
  download,
  refreshCw,
  link,
  copy,
  check,
  externalLink,
  clock,
  triangleAlert,
  logOut,
  userRound,
  imageUp,
  upload,
  userPlus,
  pencil,
  trash,
  shield,
  contact,
} as const;

export type IconName = keyof typeof ICONS;
