const express = require('express');
const router = express.Router();
const { client } = require('./apiClient');

const LANGUAGES = [
  { code: 'hi', label: 'Hindi' },
  { code: 'bn', label: 'Bengali' },
  { code: 'sat', label: 'Santali' },   // widely spoken in Jharkhand/tribal belt -- relevant to remote-area scope
  { code: 'or', label: 'Odia' },
  { code: 'en', label: 'English' },
];

router.get('/', async (req, res) => {
  const api = client(req.session.token);

  const [historyResp, syncResp] = await Promise.all([
    api.get(`/api/service-record/history/1`), // demo employeeId; wire to real session user id in production
    api.get('/api/sync/status'),
  ]);

  res.render('dashboard', {
    fullName: req.session.fullName,
    departmentCode: req.session.departmentCode,
    languages: LANGUAGES,
    records: historyResp.status === 200 ? historyResp.data : [],
    syncStatus: syncResp.status === 200 ? syncResp.data : { online: false, label: 'Unknown' },
  });
});

module.exports = router;
