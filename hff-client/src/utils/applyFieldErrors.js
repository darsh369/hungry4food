import { fieldErrors } from 'api/client';

/** Shows server-side validation errors next to the matching antd form fields. Returns true if any were shown. */
export default function applyFieldErrors(form, error) {
  const errors = fieldErrors(error);
  const fields = Object.entries(errors).map(([name, msg]) => ({ name: name.split('.'), errors: [msg] }));
  if (fields.length) form.setFields(fields);
  return fields.length > 0;
}
