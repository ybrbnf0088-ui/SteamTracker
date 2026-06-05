const express = require('express');
const path = require('path');

const app = express();
const PORT = 3000;

app.use(express.json()); 
app.use(express.static(path.join(__dirname, 'public')));

// Фейковая база данных
const users = {
    'admin': { role: 'premium', password: '123' },
    'guest': { role: 'basic', password: '000' }
};

app.post('/api/login', (req, res) => {
    const { username, password } = req.body;
    if (users[username] && users[username].password === password) {
        res.json({ success: true, role: users[username].role, username });
    } else {
        res.status(401).json({ success: false, message: 'Неверный логин или пароль' });
    }
});

// Генератор данных: теперь выдает цену продажи, цену покупки и объем
function generateMarketData(startDateStr, endDateStr, basePrice) {
    const data = [];
    const start = new Date(startDateStr);
    const end = new Date(endDateStr);
    const diffDays = Math.ceil(Math.abs(end - start) / (1000 * 60 * 60 * 24));
    
    let currentSellPrice = basePrice;
    
    for (let i = 0; i <= diffDays; i++) {
        const currentDate = new Date(start);
        currentDate.setDate(start.getDate() + i);
        const dateString = currentDate.toISOString().split('T')[0];
        
        currentSellPrice = currentSellPrice + (Math.random() * 30 - 15);
        const finalSellPrice = parseFloat(Math.max(10, currentSellPrice).toFixed(2));
        
        // Цена ордеров на покупку (buy orders) обычно на 2-5% ниже цены продажи
        const finalBuyPrice = parseFloat((finalSellPrice * (0.95 - Math.random() * 0.03)).toFixed(2));
        
        const volume = Math.floor(Math.random() * 100) + 10;

        data.push({ time: dateString, sellPrice: finalSellPrice, buyPrice: finalBuyPrice, volume: volume });
    }
    return data;
}

app.get('/api/market/:skinName', (req, res) => {
    const { skinName } = req.params;
    const { startDate, endDate } = req.query;
    
    if (!startDate || !endDate) return res.status(400).json({ success: false, message: 'Неверные даты' });

    const data = generateMarketData(startDate, endDate, 1500); 
    res.json({ success: true, skin: skinName, data });
});

app.post('/api/alert', (req, res) => {
    const { skinName, targetPrice, role } = req.body;
    if (role !== 'premium') return res.status(403).json({ success: false, message: 'Требуется Premium подписка!' });
    res.json({ success: true, message: `Уведомление установлено! Ждем цену ${targetPrice} руб.` });
});

// CSV-отчет теперь включает 4 столбца
app.get('/api/download/:skinName', (req, res) => {
    const { skinName } = req.params;
    const { startDate, endDate } = req.query;

    if (!startDate || !endDate) return res.status(400).send("Не указан период");

    const data = generateMarketData(startDate, endDate, 1500); 
    
    let csvContent = '\uFEFF'; 
    csvContent += "Дата;Цена Продажи (RUB);Цена Покупки (RUB);Объем (шт)\n";
    
    data.forEach(row => {
        // Переворачиваем дату из 2026-03-24 в привычный формат 24.03.2026
        const [year, month, day] = row.time.split('-');
        const ruDate = `${day}.${month}.${year}`;
        
        csvContent += `${ruDate};${row.sellPrice};${row.buyPrice};${row.volume}\n`;
    });

    res.setHeader('Content-Type', 'text/csv; charset=utf-8');
    res.setHeader('Content-Disposition', `attachment; filename="CS2_Market_${skinName.replace(/ /g, '_')}.csv"`);
    res.send(csvContent);
});

app.listen(PORT, () => console.log(`CS Market Tracker запущен: http://localhost:${PORT}`));